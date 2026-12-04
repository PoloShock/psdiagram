/*
 * PS Diagram.exe - native Windows launcher for psdiagram.jar.
 *
 * Same behaviour as the original C# (.NET 2.0) launcher, but with no .NET dependency:
 * 1. psdiagram.jar is looked up in the current directory, then in the directory of this exe;
 * 2. it is started with the bundled jre\bin\javaw.exe, else with %JAVA_HOME%\bin\javaw.exe,
 *    else (after a warning) through the shell's .jar association;
 * 3. the command-line arguments are passed through unchanged (file associations use "%1").
 * Exit codes: 0 = started, 1 = psdiagram.jar not found, 2 = start failed, 3 = Java can't run from its folder.
 *
 * javaw.exe reads its command line in the ANSI code page, so a character outside it (e.g. "č" in a user name on
 * a Western European Windows) gets lost. Java can't start at all from a folder with such a character (it finds
 * its own files through ANSI paths, in every version up to 25), so then the launcher shows a message asking to
 * move the PS Diagram folder (bundled Java) or to change JAVA_HOME. Otherwise:
 * - when the jar path isn't ANSI-safe, javaw starts in the jar's directory and gets the jar name only;
 * - both checks look at the long form of the path, since Java expands 8.3 short names first;
 * - the arguments are also passed as -Dpsdiagram.args=<base64url of the UTF-8 arguments joined by '\n'>, which
 *   is pure ASCII (PS Diagram's LaunchArgs decodes it). Arguments naming an existing file are made absolute
 *   first, since the working directory may change.
 *
 * Build: build.ps1 (pinned WinLibs MinGW-w64 i686), output dist/PS Diagram.exe. Tests: build.ps1 -Test
 * (test/launcher_test.c, compiled with LAUNCHER_NO_MAIN).
 */
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <shellapi.h>
#include <wchar.h>

#define PSDIAGRAM_FILE L"psdiagram.jar"
#define ARGS_PROPERTY L"-Dpsdiagram.args="
#define MAX_LONG_PATH 32768

static wchar_t currentDir[MAX_LONG_PATH];
static wchar_t selfDir[MAX_LONG_PATH];
static wchar_t buf[MAX_LONG_PATH];
static wchar_t javaHome[MAX_LONG_PATH];
static wchar_t jarPath[MAX_LONG_PATH];
static wchar_t javaw[MAX_LONG_PATH];
static wchar_t cmdLine[MAX_LONG_PATH];
static wchar_t message[MAX_LONG_PATH];
static wchar_t encodedArgs[MAX_LONG_PATH];
static wchar_t joinedArgs[MAX_LONG_PATH];
static wchar_t fullPath[MAX_LONG_PATH];
static wchar_t longJar[MAX_LONG_PATH];
static wchar_t longJavaw[MAX_LONG_PATH];
static char utf8Args[3 * MAX_LONG_PATH];

/* dst = dir + '\' + name (the separator is added only when dir doesn't end with one) */
static int joinPath(wchar_t *dst, size_t dstLen, const wchar_t *dir, const wchar_t *name)
{
    size_t len = wcslen(dir);
    const wchar_t *sep = (len > 0 && (dir[len - 1] == L'\\' || dir[len - 1] == L'/')) ? L"" : L"\\";
    int n = _snwprintf(dst, dstLen, L"%ls%ls%ls", dir, sep, name);
    return n >= 0 && (size_t) n < dstLen;
}

static int fileExists(const wchar_t *path)
{
    DWORD attr = GetFileAttributesW(path);
    return attr != INVALID_FILE_ATTRIBUTES && !(attr & FILE_ATTRIBUTE_DIRECTORY);
}

/* whether the ANSI code page can express s exactly (javaw would read it unchanged) */
static int isAnsiSafe(const wchar_t *s)
{
    BOOL usedDefault = FALSE;
    if (GetACP() == CP_UTF8) {
        return 1;
    }
    if (WideCharToMultiByte(CP_ACP, WC_NO_BEST_FIT_CHARS, s, -1, NULL, 0, NULL, &usedDefault) == 0) {
        return 0;
    }
    return !usedDefault;
}

/* the index of the first character of s the ANSI code page can't express, or -1 */
static int firstNonAnsiChar(const wchar_t *s)
{
    int i;
    for (i = 0; s[i]; i++) {
        /* a surrogate pair is checked as a whole */
        int pair = s[i] >= 0xD800 && s[i] <= 0xDBFF && s[i + 1] >= 0xDC00 && s[i + 1] <= 0xDFFF;
        wchar_t ch[3] = {s[i], pair ? s[i + 1] : 0, 0};
        if (!isAnsiSafe(ch)) {
            return i;
        }
        i += pair;
    }
    return -1;
}

/* the arguments part of a raw command line: argv[0] is skipped with the same rules as the CRT */
static const wchar_t *argumentsTail(const wchar_t *p)
{
    if (*p == L'"') {
        p++;
        while (*p && *p != L'"') {
            p++;
        }
        if (*p == L'"') {
            p++;
        }
    } else {
        while (*p && *p != L' ' && *p != L'\t') {
            p++;
        }
    }
    while (*p == L' ' || *p == L'\t') {
        p++;
    }
    return p;
}

/* unpadded base64url of in[0..len) into out; returns 0 when it doesn't fit */
static int base64url(const unsigned char *in, size_t len, wchar_t *out, size_t outLen)
{
    static const char alphabet[] = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
    size_t i;
    size_t o = 0;
    for (i = 0; i < len; i += 3) {
        unsigned long chunk = (unsigned long) in[i] << 16;
        size_t rest = len - i;
        if (rest > 1) {
            chunk |= (unsigned long) in[i + 1] << 8;
        }
        if (rest > 2) {
            chunk |= in[i + 2];
        }
        if (o + 4 >= outLen) {
            return 0;
        }
        out[o++] = (wchar_t) alphabet[(chunk >> 18) & 63];
        out[o++] = (wchar_t) alphabet[(chunk >> 12) & 63];
        if (rest > 1) {
            out[o++] = (wchar_t) alphabet[(chunk >> 6) & 63];
        }
        if (rest > 2) {
            out[o++] = (wchar_t) alphabet[chunk & 63];
        }
    }
    out[o] = L'\0';
    return 1;
}

/*
 * The arguments of a full command line (argv[0] skipped), each one that names an existing file made absolute,
 * joined by '\n', as UTF-8 in base64url. out = "" when there are no arguments. Returns 0 when it doesn't fit.
 */
static int encodeArguments(const wchar_t *commandLine, wchar_t *out, size_t outLen)
{
    int argc = 0;
    int i;
    int bytes;
    size_t used = 0;
    wchar_t **argv;

    out[0] = L'\0';
    argv = CommandLineToArgvW(commandLine, &argc);
    if (argv == NULL) {
        return 0;
    }
    joinedArgs[0] = L'\0';
    for (i = 1; i < argc; i++) {
        const wchar_t *arg = argv[i];
        DWORD len;
        int n;
        if (fileExists(arg)) {
            len = GetFullPathNameW(arg, MAX_LONG_PATH, fullPath, NULL);
            if (len > 0 && len < MAX_LONG_PATH) {
                arg = fullPath;
            }
        }
        n = _snwprintf(joinedArgs + used, MAX_LONG_PATH - used, L"%ls%ls", i > 1 ? L"\n" : L"", arg);
        if (n < 0 || (size_t) n >= MAX_LONG_PATH - used) {
            LocalFree(argv);
            return 0;
        }
        used += (size_t) n;
    }
    LocalFree(argv);
    if (argc < 2) {
        return 1;
    }
    bytes = WideCharToMultiByte(CP_UTF8, 0, joinedArgs, (int) used, utf8Args, (int) sizeof(utf8Args), NULL, NULL);
    if (bytes <= 0 && used > 0) {
        return 0;
    }
    return base64url((const unsigned char *) utf8Args, (size_t) bytes, out, outLen);
}

/*
 * "javaw" [-Dpsdiagram.args=…] -jar "jar" [args]; the jar by name only when relativeJar (javaw then starts in
 * the jar's directory). Returns 0 when it doesn't fit.
 */
static int buildJavawCommand(wchar_t *dst, size_t dstLen, const wchar_t *javawPath, const wchar_t *jar,
        int relativeJar, const wchar_t *encoded, const wchar_t *args)
{
    const wchar_t *jarArg = jar;
    int n;
    if (relativeJar) {
        const wchar_t *slash = wcsrchr(jar, L'\\');
        jarArg = slash != NULL ? slash + 1 : jar;
    }
    n = _snwprintf(dst, dstLen, L"\"%ls\"%ls%ls -jar \"%ls\"%ls%ls", javawPath,
            *encoded ? L" " ARGS_PROPERTY : L"", encoded, jarArg, *args ? L" " : L"", args);
    return n >= 0 && (size_t) n < dstLen;
}

/* the long form of path (8.3 short names expanded, as Java does), or path itself when that fails */
static void toLongPath(const wchar_t *path, wchar_t *out, size_t outLen)
{
    DWORD len = GetLongPathNameW(path, out, (DWORD) outLen);
    if (len == 0 || len >= outLen) {
        _snwprintf(out, outLen, L"%ls", path);
        out[outLen - 1] = L'\0';
    }
}

/*
 * The message for exit code 3: Java can't start from a folder whose path has a character outside the ANSI code
 * page (it looks for its own files through ANSI paths). With the bundled Java it asks the user to move the PS Diagram
 * folder, with Java from JAVA_HOME (fromJavaHome) to change JAVA_HOME. javawPath is the long form. Returns 0 (and
 * writes nothing) when javawPath is ANSI-safe.
 */
static int nonAnsiJavaMessage(wchar_t *dst, size_t dstLen, const wchar_t *javawPath, int fromJavaHome)
{
    int bad = firstNonAnsiChar(javawPath);
    wchar_t ch[3] = {0, 0, 0};
    if (bad < 0) {
        return 0;
    }
    ch[0] = javawPath[bad];
    if (ch[0] >= 0xD800 && ch[0] <= 0xDBFF) {
        ch[1] = javawPath[bad + 1];
    }
    /* "PS Diagram" = non-breaking space, so Windows' auto-wrap never splits it */
    if (fromJavaHome) {
        _snwprintf(dst, dstLen,
                L"PS Diagram nelze spustit, protože cesta k Javě z proměnné JAVA_HOME obsahuje znak \x201E%ls\x201C, "
                L"se kterým Java na tomto počítači neumí pracovat:\n%ls\n\n"
                L"Nastavte prosím JAVA_HOME na Javu v umístění bez tohoto znaku, nebo použijte PS Diagram "
                L"s přibalenou Javou (složka jre).",
                ch, javawPath);
        dst[dstLen - 1] = L'\0';
        return 1;
    }
    _snwprintf(dst, dstLen,
            L"PS Diagram nelze spustit, protože cesta k Javě obsahuje znak \x201E%ls\x201C, "
            L"se kterým Java na tomto počítači neumí pracovat:\n%ls\n\n"
            L"Přesuňte prosím složku s PS Diagramem do umístění bez tohoto znaku, například do C:\\PS Diagram.",
            ch, javawPath);
    dst[dstLen - 1] = L'\0';
    return 1;
}

#ifndef LAUNCHER_NO_MAIN

/* "Při spuštění launcheru nastala chyba" with the Windows error text, then exit code 2 */
static void failWithError(DWORD error, const wchar_t *what)
{
    wchar_t *sysMsg = NULL;
    FormatMessageW(FORMAT_MESSAGE_ALLOCATE_BUFFER | FORMAT_MESSAGE_FROM_SYSTEM | FORMAT_MESSAGE_IGNORE_INSERTS,
            NULL, error, 0, (LPWSTR) &sysMsg, 0, NULL);
    _snwprintf(message, MAX_LONG_PATH, L"Při spuštění launcheru nastala chyba:\n%ls\n%ls (%lu)",
            what, sysMsg ? sysMsg : L"", (unsigned long) error);
    message[MAX_LONG_PATH - 1] = L'\0';
    MessageBoxW(NULL, message, L"Chyba", MB_OK | MB_ICONERROR);
    ExitProcess(2);
}

/* the nonAnsiJavaMessage, then exit code 3, when Java can't start from its folder */
static void failOnNonAnsiJava(const wchar_t *javawPath, int fromJavaHome)
{
    toLongPath(javawPath, longJavaw, MAX_LONG_PATH);
    if (nonAnsiJavaMessage(message, MAX_LONG_PATH, longJavaw, fromJavaHome)) {
        MessageBoxW(NULL, message, L"Chyba: nevhodné umístění", MB_OK | MB_ICONERROR);
        ExitProcess(3);
    }
}

/* starts javaw; fromJavaHome: javawPath comes from JAVA_HOME, not from the bundled jre\ */
static void startJavaw(const wchar_t *javawPath, const wchar_t *jarDir, int fromJavaHome, const wchar_t *args)
{
    STARTUPINFOW si;
    PROCESS_INFORMATION pi;
    int relativeJar;
    failOnNonAnsiJava(javawPath, fromJavaHome);
    /* the long form decides: Java expands 8.3 short names before using a path */
    toLongPath(jarPath, longJar, MAX_LONG_PATH);
    relativeJar = !isAnsiSafe(longJar);
    if (!encodeArguments(GetCommandLineW(), encodedArgs, MAX_LONG_PATH)
            || !buildJavawCommand(cmdLine, MAX_LONG_PATH, javawPath, jarPath, relativeJar, encodedArgs, args)) {
        failWithError(ERROR_FILENAME_EXCED_RANGE, javawPath);
    }
    ZeroMemory(&si, sizeof(si));
    si.cb = sizeof(si);
    ZeroMemory(&pi, sizeof(pi));
    if (!CreateProcessW(javawPath, cmdLine, NULL, NULL, FALSE, 0, NULL, relativeJar ? jarDir : NULL, &si, &pi)) {
        failWithError(GetLastError(), javawPath);
    }
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);
}

int WINAPI wWinMain(HINSTANCE hInstance, HINSTANCE hPrevInstance, PWSTR pCmdLine, int nCmdShow)
{
    const wchar_t *pathToUse = NULL;
    const wchar_t *args = argumentsTail(GetCommandLineW());
    DWORD len;
    wchar_t *slash;
    (void) hInstance;
    (void) hPrevInstance;
    (void) pCmdLine;
    (void) nCmdShow;

    len = GetCurrentDirectoryW(MAX_LONG_PATH, currentDir);
    if (len == 0 || len >= MAX_LONG_PATH) {
        failWithError(GetLastError(), L"GetCurrentDirectory");
    }
    len = GetModuleFileNameW(NULL, selfDir, MAX_LONG_PATH);
    if (len == 0 || len >= MAX_LONG_PATH) {
        failWithError(GetLastError(), L"GetModuleFileName");
    }
    slash = wcsrchr(selfDir, L'\\');
    if (slash != NULL) {
        *slash = L'\0';
    }

    if (joinPath(buf, MAX_LONG_PATH, currentDir, PSDIAGRAM_FILE) && fileExists(buf)) {
        pathToUse = currentDir;
    } else if (joinPath(buf, MAX_LONG_PATH, selfDir, PSDIAGRAM_FILE) && fileExists(buf)) {
        pathToUse = selfDir;
    }

    if (pathToUse != NULL) {
        joinPath(jarPath, MAX_LONG_PATH, pathToUse, PSDIAGRAM_FILE);

        if (joinPath(javaw, MAX_LONG_PATH, pathToUse, L"jre\\bin\\javaw.exe") && fileExists(javaw)) {
            /* launch through own JRE */
            startJavaw(javaw, pathToUse, 0, args);
        } else if ((len = GetEnvironmentVariableW(L"JAVA_HOME", javaHome, MAX_LONG_PATH)) > 0
                && len < MAX_LONG_PATH
                && joinPath(javaw, MAX_LONG_PATH, javaHome, L"bin\\javaw.exe") && fileExists(javaw)) {
            /* launch through local JRE */
            startJavaw(javaw, pathToUse, 1, args);
        } else {
            /* just try to launch it anyway */
            HINSTANCE result;
            /* break between the sentences; "PS Diagram" = non-breaking space, so Windows' auto-wrap never splits it */
            MessageBoxW(NULL, L"Nepodařilo se lokalizovat Java Runtime Environment.\nPS Diagram pravděpodobně nebude možné spustit.",
                    L"Chyba: JRE nebylo nalezeno", MB_OK | MB_ICONWARNING);
            result = ShellExecuteW(NULL, NULL, jarPath, *args ? args : NULL, NULL, SW_SHOWNORMAL);
            if ((INT_PTR) result <= 32) {
                failWithError(GetLastError(), jarPath);
            }
        }
    } else {
        if (lstrcmpiW(currentDir, selfDir) != 0) {
            _snwprintf(buf, MAX_LONG_PATH, L"%ls\n%ls", currentDir, selfDir);
        } else {
            _snwprintf(buf, MAX_LONG_PATH, L"%ls", currentDir);
        }
        buf[MAX_LONG_PATH - 1] = L'\0';
        _snwprintf(message, MAX_LONG_PATH, L"Potřebný soubor \"%ls\" nebyl nalezen.\n\nOčekávaná umístění:\n%ls",
                PSDIAGRAM_FILE, buf);
        message[MAX_LONG_PATH - 1] = L'\0';
        MessageBoxW(NULL, message, L"Chyba: soubor nenalezen", MB_OK | MB_ICONERROR);
        return 1;
    }

    return 0;
}

#endif /* LAUNCHER_NO_MAIN */
