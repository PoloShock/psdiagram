/*
 * PS Diagram.exe - native Windows launcher for psdiagram.jar.
 *
 * Same behaviour as the original C# (.NET 2.0) launcher, but with no .NET dependency:
 * 1. psdiagram.jar is looked up in the current directory, then in the directory of this exe;
 * 2. with the bundled Java (jre\), the launcher runs Java inside its own process: it loads jre\bin\client\jvm.dll
 *    (or server\) and calls the jar's main class through JNI, as java.exe does. If that can't be loaded, it starts
 *    jre\bin\javaw.exe. Without the bundled Java it starts %JAVA_HOME%\bin\javaw.exe, else (after a warning) the
 *    jar through the shell's .jar association;
 * 3. the command-line arguments are passed through unchanged (file associations use "%1").
 * Exit codes: 0 = started (javaw) or the app's own exit code (in-process), 1 = psdiagram.jar not found,
 * 2 = start failed, 3 = Java can't run from its folder, 4 = the main class threw an exception (in-process).
 *
 * Code pages: the manifest sets activeCodePage=UTF-8, so on Windows 10 1903 and newer the ANSI code page of this
 * process, and so of the Java inside it, is UTF-8, and Java works with any path. Older Windows ignores that
 * setting, and so does every other process (javaw, cmd). There a character outside the ANSI code page (e.g. "č"
 * in a user name on a Western European Windows) gets lost: javaw reads its command line in the ANSI code page,
 * and Java can't start at all from a folder with such a character (it finds its own files through ANSI paths, in
 * every version up to 25), so then the launcher shows a message asking to move the PS Diagram folder (bundled
 * Java) or to change JAVA_HOME. Otherwise:
 * - when the jar path isn't ANSI-safe, Java starts in the jar's directory and gets the jar name only;
 * - both checks look at the long form of the path, since Java expands 8.3 short names first;
 * - the arguments are also passed as -Dpsdiagram.args=<base64url of the UTF-8 arguments joined by '\n'>, which
 *   is pure ASCII (PS Diagram's LaunchArgs decodes it). Arguments naming an existing file are made absolute
 *   first, since the working directory may change. In-process, main() also gets the arguments exactly, as
 *   UTF-16.
 *
 * Splash screen (in-process): the launcher shows the jar's SplashScreen-Image through jre\bin\splashscreen.dll,
 * as java.exe does, but it also picks the HiDPI variant inside the jar (splash@150pct.png, splash@2x.png, ...),
 * which java.exe never finds there (JDK-8261687), and the nearest one when there is none for the screen's scale. The jar is read with the zip format's own structures and
 * puff.c (zlib's minimal inflate, puff\, unchanged, zlib license).
 *
 * Language: the messages and the splash screen follow PS Diagram's UI language, the setting <language> in
 * %USERPROFILE%\.psdiagram\settings.xml (cs or en), else the Windows display language (Czech and Slovak give Czech,
 * anything else English). The Czech UI shows the splash image with "_cs" (img/splash_cs.png and its HiDPI variants)
 * when the jar has it, every other one the jar's SplashScreen-Image.
 *
 * Build: build.ps1 (pinned WinLibs MinGW-w64 i686, JNI headers of the dev JDK 11), output dist/PS Diagram.exe.
 * Tests: build.ps1 -Test (test/launcher_test.c, compiled with LAUNCHER_NO_MAIN).
 */
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <shellapi.h>
#include <wchar.h>
#include <string.h>
#include <jni.h>
#include "puff/puff.h"

#define PSDIAGRAM_FILE L"psdiagram.jar"
#define ARGS_PROPERTY L"-Dpsdiagram.args="
#define SPLASH_KEY "SplashScreen-Image"
/* the largest jar entry read into memory (manifest, splash image) */
#define MAX_ENTRY_SIZE (16UL * 1024 * 1024)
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

/* ---- the UI language ---- */

#define UI_CZECH 0
#define UI_ENGLISH 1
/* the Czech UI's splash image: the SplashScreen-Image with this before its extension (img/splash_cs.png) */
#define CZECH_SPLASH_SUFFIX "_cs"

/*
 * The launcher's messages in one language. "PS Diagram" has a non-breaking space, so Windows' auto-wrap never
 * splits it ("C:\\PS Diagram" is a folder name and keeps the normal one).
 */
typedef struct {
    const wchar_t *errorTitle;
    const wchar_t *startError;        /* what failed, the Windows error text, the error code */
    const wchar_t *locationTitle;
    const wchar_t *nonAnsiBundled;    /* the character, the path to javaw */
    const wchar_t *nonAnsiJavaHome;   /* the character, the path to javaw */
    const wchar_t *cantStartTitle;
    const wchar_t *exceptionTitle;
    const wchar_t *unknownException;
    const wchar_t *noJreTitle;
    const wchar_t *noJre;             /* a break between the sentences */
    const wchar_t *noJarTitle;
    const wchar_t *noJar;             /* the jar's name, the expected folders */
} Texts;

static const Texts CZECH_TEXTS = {
    L"Chyba",
    L"Při spuštění launcheru nastala chyba:\n%ls\n%ls (%lu)",
    L"Chyba: nevhodné umístění",
    L"PS Diagram nelze spustit, protože cesta k Javě obsahuje znak \x201E%ls\x201C, "
    L"se kterým Java na tomto počítači neumí pracovat:\n%ls\n\n"
    L"Přesuňte prosím složku s PS Diagramem do umístění bez tohoto znaku, například do C:\\PS Diagram.",
    L"PS Diagram nelze spustit, protože cesta k Javě z proměnné JAVA_HOME obsahuje znak \x201E%ls\x201C, "
    L"se kterým Java na tomto počítači neumí pracovat:\n%ls\n\n"
    L"Nastavte prosím JAVA_HOME na Javu v umístění bez tohoto znaku, nebo použijte PS Diagram "
    L"s přibalenou Javou (složka jre).",
    L"Chyba: PS Diagram nelze spustit",
    L"Chyba: výjimka v PS Diagramu",
    L"(neznámá výjimka)",
    L"Chyba: JRE nebylo nalezeno",
    L"Nepodařilo se lokalizovat Java Runtime Environment.\nPS Diagram pravděpodobně nebude možné spustit.",
    L"Chyba: soubor nenalezen",
    L"Potřebný soubor \"%ls\" nebyl nalezen.\n\nOčekávaná umístění:\n%ls"
};

static const Texts ENGLISH_TEXTS = {
    L"Error",
    L"An error occurred while starting PS Diagram:\n%ls\n%ls (%lu)",
    L"Error: unsuitable location",
    L"PS Diagram can't start because the path to Java contains the character \x201C%ls\x201D, "
    L"which Java can't handle on this computer:\n%ls\n\n"
    L"Please move the PS Diagram folder to a location without this character, for example C:\\PS Diagram.",
    L"PS Diagram can't start because the path to Java in the JAVA_HOME variable contains the character "
    L"\x201C%ls\x201D, which Java can't handle on this computer:\n%ls\n\n"
    L"Please point JAVA_HOME to a Java in a location without this character, or use PS Diagram "
    L"with its bundled Java (the jre folder).",
    L"Error: PS Diagram can't start",
    L"Error: exception in PS Diagram",
    L"(unknown exception)",
    L"Error: Java not found",
    L"Couldn't find a Java Runtime Environment.\nPS Diagram probably won't start.",
    L"Error: file not found",
    L"The required file \"%ls\" wasn't found.\n\nExpected locations:\n%ls"
};

/* the messages in the UI language; wWinMain sets them first, Czech until then */
static const Texts *texts = &CZECH_TEXTS;

/*
 * The UI language set in PS Diagram's settings.xml, from its content: the text of <language>, "cs" or "en", white
 * space around it allowed. Returns UI_CZECH, UI_ENGLISH, or -1 when it is missing or something else.
 */
static int settingsLanguage(const char *xml, unsigned long len)
{
    static const char open[] = "<language>";
    unsigned long openLen = sizeof(open) - 1;
    unsigned long p;
    for (p = 0; p + openLen <= len; p++) {
        if (memcmp(xml + p, open, openLen) == 0) {
            unsigned long start = p + openLen;
            unsigned long end;
            while (start < len && (xml[start] == ' ' || xml[start] == '\t' || xml[start] == '\r' || xml[start] == '\n')) {
                start++;
            }
            end = start;
            while (end < len && xml[end] != '<' && xml[end] != ' ' && xml[end] != '\t' && xml[end] != '\r'
                    && xml[end] != '\n') {
                end++;
            }
            if (end - start == 2 && memcmp(xml + start, "cs", 2) == 0) {
                return UI_CZECH;
            }
            if (end - start == 2 && memcmp(xml + start, "en", 2) == 0) {
                return UI_ENGLISH;
            }
            return -1;
        }
    }
    return -1;
}

/* the UI language for a Windows display language: Czech and Slovak give Czech, anything else English */
static int systemLanguage(LANGID displayLanguage)
{
    WORD primary = PRIMARYLANGID(displayLanguage);
    return primary == LANG_CZECH || primary == LANG_SLOVAK ? UI_CZECH : UI_ENGLISH;
}

/*
 * The message for exit code 3: Java can't start from a folder whose path has a character outside the ANSI code
 * page (it looks for its own files through ANSI paths), in the UI language. With the bundled Java it asks the user to
 * move the PS Diagram folder, with Java from JAVA_HOME (fromJavaHome) to change JAVA_HOME. javawPath is the long form. Returns 0 (and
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
    _snwprintf(dst, dstLen, fromJavaHome ? texts->nonAnsiJavaHome : texts->nonAnsiBundled, ch, javawPath);
    dst[dstLen - 1] = L'\0';
    return 1;
}

/* little-endian fields of the zip format */
static unsigned long le16(const unsigned char *p)
{
    return (unsigned long) p[0] | ((unsigned long) p[1] << 8);
}

static unsigned long le32(const unsigned char *p)
{
    return (unsigned long) p[0] | ((unsigned long) p[1] << 8) | ((unsigned long) p[2] << 16)
            | ((unsigned long) p[3] << 24);
}

/* CRC-32 (the zip/PNG polynomial), bit by bit: the entries read here are small */
static unsigned long crc32(const unsigned char *data, unsigned long len)
{
    unsigned long crc = 0xFFFFFFFFUL;
    unsigned long i;
    int bit;
    for (i = 0; i < len; i++) {
        crc ^= data[i];
        for (bit = 0; bit < 8; bit++) {
            crc = (crc >> 1) ^ (0xEDB88320UL & (0UL - (crc & 1)));
        }
    }
    return crc ^ 0xFFFFFFFFUL;
}

/* len bytes at offset of an open file; returns 1 when all were read */
static int readAt(HANDLE file, unsigned long offset, void *dst, unsigned long len)
{
    OVERLAPPED at;
    DWORD read = 0;
    ZeroMemory(&at, sizeof(at));
    at.Offset = offset;
    return len == 0 || (ReadFile(file, dst, len, &read, &at) && read == len);
}

/*
 * The entry name of the zip (jar) file zipPath, stored or deflated, into a new HeapAlloc block: *data (the caller
 * HeapFrees it) of *size bytes. Returns 0 when the file or the entry is missing, damaged (CRC) or not supported:
 * zip64, encryption, another compression method, or more than MAX_ENTRY_SIZE bytes.
 */
static int zipReadEntry(const wchar_t *zipPath, const char *name, unsigned char **data, unsigned long *size)
{
    HANDLE heap = GetProcessHeap();
    HANDLE file;
    LARGE_INTEGER fileSize;
    unsigned long total;
    unsigned long tailLen;
    unsigned long cdSize;
    unsigned long cdOffset;
    unsigned long p;
    unsigned long nameLen = (unsigned long) strlen(name);
    unsigned char *tail = NULL;
    unsigned char *cd = NULL;
    unsigned char *packed = NULL;
    unsigned char *out = NULL;
    const unsigned char *eocd = NULL;
    const unsigned char *entry = NULL;
    unsigned char local[30];
    int ok = 0;
    long i;

    *data = NULL;
    *size = 0;
    file = CreateFileW(zipPath, GENERIC_READ, FILE_SHARE_READ, NULL, OPEN_EXISTING, 0, NULL);
    if (file == INVALID_HANDLE_VALUE) {
        return 0;
    }
    if (!GetFileSizeEx(file, &fileSize) || fileSize.QuadPart < 22 || fileSize.QuadPart > 0xFFFFFFFFLL) {
        goto done;
    }
    total = (unsigned long) fileSize.QuadPart;

    /* the end of central directory record: the last 22 bytes, plus a comment of up to 64 KB */
    tailLen = total < 22 + 65535 ? total : 22 + 65535;
    tail = (unsigned char *) HeapAlloc(heap, 0, tailLen);
    if (tail == NULL || !readAt(file, total - tailLen, tail, tailLen)) {
        goto done;
    }
    for (i = (long) tailLen - 22; i >= 0; i--) {
        if (le32(tail + i) == 0x06054B50UL && (unsigned long) i + 22 + le16(tail + i + 20) == tailLen) {
            eocd = tail + i;
            break;
        }
    }
    if (eocd == NULL) {
        goto done;
    }
    cdSize = le32(eocd + 12);
    cdOffset = le32(eocd + 16);
    if (cdOffset > total || cdSize > total - cdOffset) {
        goto done;
    }
    cd = (unsigned char *) HeapAlloc(heap, 0, cdSize ? cdSize : 1);
    if (cd == NULL || !readAt(file, cdOffset, cd, cdSize)) {
        goto done;
    }

    /* the central directory entry with that name */
    for (p = 0; cdSize - p >= 46 && le32(cd + p) == 0x02014B50UL;) {
        unsigned long n = le16(cd + p + 28);
        unsigned long next = 46 + n + le16(cd + p + 30) + le16(cd + p + 32);
        if (next > cdSize - p) {
            break;
        }
        if (n == nameLen && memcmp(cd + p + 46, name, nameLen) == 0) {
            entry = cd + p;
            break;
        }
        p += next;
    }
    if (entry != NULL && !(le16(entry + 8) & 1) /* encrypted */) {
        unsigned long method = le16(entry + 10);
        unsigned long crc = le32(entry + 16);
        unsigned long packedSize = le32(entry + 20);
        unsigned long fullSize = le32(entry + 24);
        unsigned long localOffset = le32(entry + 42);
        unsigned long dataOffset;
        unsigned long outLen = fullSize;
        unsigned long inLen = packedSize;

        if ((method != 0 && method != 8) || fullSize > MAX_ENTRY_SIZE || packedSize > total
                || localOffset > total - 30 || !readAt(file, localOffset, local, 30)
                || le32(local) != 0x04034B50UL) {
            goto done;
        }
        dataOffset = localOffset + 30 + le16(local + 26) + le16(local + 28);
        if (dataOffset > total || packedSize > total - dataOffset) {
            goto done;
        }
        packed = (unsigned char *) HeapAlloc(heap, 0, packedSize ? packedSize : 1);
        out = (unsigned char *) HeapAlloc(heap, 0, fullSize ? fullSize : 1);
        if (packed == NULL || out == NULL || !readAt(file, dataOffset, packed, packedSize)) {
            goto done;
        }
        if (method == 0) {
            if (packedSize != fullSize) {
                goto done;
            }
            memcpy(out, packed, fullSize);
        } else if (puff(out, &outLen, packed, &inLen) != 0 || outLen != fullSize) {
            goto done;
        }
        if (crc32(out, fullSize) != crc) {
            goto done;
        }
        *data = out;
        *size = fullSize;
        out = NULL;
        ok = 1;
    }

done:
    CloseHandle(file);
    if (tail != NULL) {
        HeapFree(heap, 0, tail);
    }
    if (cd != NULL) {
        HeapFree(heap, 0, cd);
    }
    if (packed != NULL) {
        HeapFree(heap, 0, packed);
    }
    if (out != NULL) {
        HeapFree(heap, 0, out);
    }
    return ok;
}

/*
 * The value of a main attribute of a jar manifest (e.g. SplashScreen-Image) into out, with continuation lines
 * (starting with a space) joined; the name is matched case-insensitively, as Java does. Returns 0 when the
 * attribute is missing or its value doesn't fit.
 */
static int manifestValue(const unsigned char *manifest, unsigned long len, const char *key, char *out,
        size_t outLen)
{
    size_t keyLen = strlen(key);
    unsigned long p = 0;
    while (p < len) {
        /* p is at the start of a line */
        if (manifest[p] == '\r' || manifest[p] == '\n') {
            return 0; /* an empty line ends the main section */
        }
        if (len - p > keyLen + 1 && _strnicmp((const char *) manifest + p, key, keyLen) == 0
                && manifest[p + keyLen] == ':' && manifest[p + keyLen + 1] == ' ') {
            size_t o = 0;
            p += (unsigned long) keyLen + 2;
            for (;;) {
                while (p < len && manifest[p] != '\r' && manifest[p] != '\n') {
                    if (o + 1 >= outLen) {
                        return 0;
                    }
                    out[o++] = (char) manifest[p++];
                }
                /* the line break: \r\n, \n or \r */
                if (p < len && manifest[p] == '\r') {
                    p++;
                }
                if (p < len && manifest[p] == '\n') {
                    p++;
                }
                if (p < len && manifest[p] == ' ') {
                    p++; /* a continuation line */
                } else {
                    break;
                }
            }
            out[o] = '\0';
            return o > 0;
        }
        while (p < len && manifest[p] != '\r' && manifest[p] != '\n') {
            p++;
        }
        if (p < len && manifest[p] == '\r') {
            p++;
        }
        if (p < len && manifest[p] == '\n') {
            p++;
        }
    }
    return 0;
}

/*
 * The HiDPI variant suffix of a splash image for the screen scale, as java.exe's splashscreen.dll names them:
 * "@150pct" (whole = 0), or "@2x" for a whole-number scale (whole = 1). Returns 0 when there is no such variant:
 * scale 1 or less, or whole = 1 with a fractional scale.
 */
static int scaleSuffix(float scale, int whole, char *dst, size_t dstLen)
{
    int pct = (int) (scale * 100);
    int n;
    if (scale <= 1.0f) {
        return 0;
    }
    if (whole) {
        if (scale * 100 != ((int) scale) * 100) {
            return 0;
        }
        n = _snprintf(dst, dstLen, "@%dx", (int) scale);
    } else {
        n = _snprintf(dst, dstLen, "@%dpct", pct);
    }
    return n > 0 && (size_t) n < dstLen;
}

/* the usual Windows scales a splash variant may exist for: 100 % to 500 % in steps of 25 % */
#define SPLASH_STEP_MIN 4
#define SPLASH_STEP_MAX 20
#define MAX_SPLASH_SCALES (SPLASH_STEP_MAX - SPLASH_STEP_MIN + 2)

/*
 * The scales whose splash variants to try, in order: the screen's own scale (when above 1, as java.exe does),
 * then the usual scales from the nearest to the farthest (of two equally near, the larger first). Scale 1 means
 * the image itself, so it is always among them. Returns their number.
 */
static int splashScales(float screen, float *out, int max)
{
    float all[MAX_SPLASH_SCALES];
    int n = 0;
    int first = 0;
    int pct = (int) (screen * 100);
    int i;
    int j;
    if (screen > 1.0f) {
        all[n++] = screen;
        first = 1;
    }
    for (i = SPLASH_STEP_MIN; i <= SPLASH_STEP_MAX; i++) {
        if (first && i * 25 == pct) {
            continue; /* the screen's own scale, already first */
        }
        all[n++] = i * 0.25f;
    }
    /* insertion sort of the usual scales by distance; the screen's own scale stays first */
    for (i = first + 1; i < n; i++) {
        float v = all[i];
        float d = v > screen ? v - screen : screen - v;
        for (j = i - 1; j >= first; j--) {
            float w = all[j];
            float e = w > screen ? w - screen : screen - w;
            if (e < d || (e == d && w > v)) {
                break;
            }
            all[j + 1] = w;
        }
        all[j + 1] = v;
    }
    if (n > max) {
        n = max;
    }
    for (i = 0; i < n; i++) {
        out[i] = all[i];
    }
    return n;
}

/* image with suffix before its extension: "img/splash.png" + "@2x" = "img/splash@2x.png" */
static int insertSuffix(char *dst, size_t dstLen, const char *image, const char *suffix)
{
    const char *dot = strrchr(image, '.');
    const char *slash = strrchr(image, '/');
    int n;
    if (dot == NULL || (slash != NULL && dot < slash)) {
        n = _snprintf(dst, dstLen, "%s%s", image, suffix);
    } else {
        n = _snprintf(dst, dstLen, "%.*s%s%s", (int) (dot - image), image, suffix, dot);
    }
    return n > 0 && (size_t) n < dstLen;
}

/*
 * The splash image for the screen scale from the jar, into a new HeapAlloc block *data (the caller HeapFrees it)
 * of *size bytes, to be shown at *scale. The base images are tried in order, and the first one the jar has in any
 * scale wins (*base = its index). For each, the scales of splashScales, each as "@150pct" first, then "@2x"
 * (whole-number scales), as splashscreen.dll looks them up; scale 1 is the base image itself. Returns 0 when the
 * jar has none of them.
 */
static int readSplash(const wchar_t *jar, const char *const *bases, int baseCount, float screen,
        unsigned char **data, unsigned long *size, float *scale, int *base)
{
    float scales[MAX_SPLASH_SCALES];
    char suffix[32];
    char variant[512];
    int count = splashScales(screen, scales, MAX_SPLASH_SCALES);
    int b;
    int i;
    int whole;
    *data = NULL;
    *size = 0;
    for (b = 0; b < baseCount; b++) {
        for (i = 0; i < count; i++) {
            int found = scales[i] == 1.0f && zipReadEntry(jar, bases[b], data, size);
            for (whole = 0; whole <= 1 && !found; whole++) {
                found = scaleSuffix(scales[i], whole, suffix, sizeof(suffix))
                        && insertSuffix(variant, sizeof(variant), bases[b], suffix)
                        && zipReadEntry(jar, variant, data, size);
            }
            if (found) {
                *scale = scales[i];
                *base = b;
                return 1;
            }
        }
    }
    return 0;
}

/*
 * A JVM option: prefix followed by value in the ANSI code page (UTF-8 under activeCodePage), which is how the JVM
 * reads its options. Returns 0 when it doesn't fit.
 */
static int jvmOption(char *dst, size_t dstLen, const char *prefix, const wchar_t *value)
{
    size_t prefixLen = strlen(prefix);
    if (prefixLen >= dstLen) {
        return 0;
    }
    memcpy(dst, prefix, prefixLen);
    if (*value == L'\0') {
        dst[prefixLen] = '\0';
        return 1;
    }
    return WideCharToMultiByte(CP_ACP, 0, value, -1, dst + prefixLen, (int) (dstLen - prefixLen), NULL, NULL) > 0;
}

#ifndef LAUNCHER_NO_MAIN

static char settingsXml[256 * 1024];

/* PS Diagram's UI language: the setting in %USERPROFILE%\.psdiagram\settings.xml, else the Windows display language */
static int readUiLanguage(void)
{
    DWORD len = GetEnvironmentVariableW(L"USERPROFILE", buf, MAX_LONG_PATH);
    if (len > 0 && len < MAX_LONG_PATH && joinPath(fullPath, MAX_LONG_PATH, buf, L".psdiagram\\settings.xml")) {
        HANDLE file = CreateFileW(fullPath, GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_WRITE, NULL, OPEN_EXISTING, 0,
                NULL);
        if (file != INVALID_HANDLE_VALUE) {
            DWORD read = 0;
            int language = -1;
            if (ReadFile(file, settingsXml, sizeof(settingsXml), &read, NULL)) {
                language = settingsLanguage(settingsXml, read);
            }
            CloseHandle(file);
            if (language >= 0) {
                return language;
            }
        }
    }
    return systemLanguage(GetUserDefaultUILanguage());
}

/* "An error occurred while starting PS Diagram" with the Windows error text, then exit code 2 */
static void failWithError(DWORD error, const wchar_t *what)
{
    wchar_t *sysMsg = NULL;
    FormatMessageW(FORMAT_MESSAGE_ALLOCATE_BUFFER | FORMAT_MESSAGE_FROM_SYSTEM | FORMAT_MESSAGE_IGNORE_INSERTS,
            NULL, error, 0, (LPWSTR) &sysMsg, 0, NULL);
    _snwprintf(message, MAX_LONG_PATH, texts->startError, what, sysMsg ? sysMsg : L"", (unsigned long) error);
    message[MAX_LONG_PATH - 1] = L'\0';
    MessageBoxW(NULL, message, texts->errorTitle, MB_OK | MB_ICONERROR);
    ExitProcess(2);
}

/* the nonAnsiJavaMessage, then exit code 3, when Java can't start from its folder */
static void failOnNonAnsiJava(const wchar_t *javawPath, int fromJavaHome)
{
    toLongPath(javawPath, longJavaw, MAX_LONG_PATH);
    if (nonAnsiJavaMessage(message, MAX_LONG_PATH, longJavaw, fromJavaHome)) {
        MessageBoxW(NULL, message, texts->locationTitle, MB_OK | MB_ICONERROR);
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

/* ---- in-process Java (the bundled jre\) ---- */

typedef jint (JNICALL *CreateJavaVM_t)(JavaVM **, void **, void *);
typedef HRESULT (WINAPI *GetDpiForMonitor_t)(HMONITOR, int, UINT *, UINT *);
typedef int (*SplashInit_t)(void);
typedef int (*SplashLoadMemory_t)(void *data, int size);
typedef void (*SplashSetFileJarName_t)(const char *fileName, const char *jarName);
typedef void (*SplashSetScaleFactor_t)(float scaleFactor);
typedef void (*SplashClose_t)(void);

/* the in-process thread's result when the JVM couldn't be created (then javaw is started instead) */
#define NO_JVM 0xFFFFFFFFUL
#define JAVA_THREAD_STACK (1024 * 1024)

static wchar_t jreBin[MAX_LONG_PATH];
static wchar_t jvmPath[MAX_LONG_PATH];
static const wchar_t *jarForJava;   /* the full jar path, or its name when Java starts in the jar's directory */
static CreateJavaVM_t createJavaVM;
static SplashClose_t splashClose;
static char ansiJar[3 * MAX_LONG_PATH];
static char optClassPath[3 * MAX_LONG_PATH + 32];
static char optCommand[3 * MAX_LONG_PATH + 32];
static char optArgs[MAX_LONG_PATH + 32];
static char splashImage[512];
static char czechSplashImage[512];
static int uiLanguage;

/* the primary monitor's scale (DPI / 96), as splashscreen.dll determines it for java.exe */
static float screenScale(void)
{
    POINT origin = {0, 0};
    HMONITOR monitor = MonitorFromPoint(origin, MONITOR_DEFAULTTOPRIMARY);
    UINT dpiX = 0;
    UINT dpiY = 0;
    wchar_t system[MAX_PATH];
    UINT len = GetSystemDirectoryW(system, MAX_PATH);
    HMODULE shcore;
    HDC dc;
    /* GetDpiForMonitor: Windows 8.1 and newer */
    if (len > 0 && len < MAX_PATH && joinPath(buf, MAX_LONG_PATH, system, L"shcore.dll")
            && (shcore = LoadLibraryW(buf)) != NULL) {
        GetDpiForMonitor_t getDpi = (GetDpiForMonitor_t) (void (*)(void)) GetProcAddress(shcore, "GetDpiForMonitor");
        if (getDpi != NULL && getDpi(monitor, 0 /* MDT_EFFECTIVE_DPI */, &dpiX, &dpiY) == S_OK && dpiX > 0) {
            return (float) dpiX / 96.0f;
        }
    }
    dc = GetDC(NULL);
    if (dc != NULL) {
        dpiX = (UINT) GetDeviceCaps(dc, LOGPIXELSX);
        ReleaseDC(NULL, dc);
    }
    return dpiX > 0 ? (float) dpiX / 96.0f : 1.0f;
}

/*
 * Shows the jar's SplashScreen-Image (for the Czech UI its "_cs" image when the jar has it) through
 * jre\bin\splashscreen.dll, as java.exe does, but with the HiDPI variant from the jar when there is one for the
 * screen's scale. No splash when anything is missing.
 */
static void showSplash(void)
{
    unsigned char *manifest;
    unsigned char *image = NULL;
    unsigned long size;
    float scale = 1.0f;
    const char *bases[2];
    int baseCount = 0;
    int base = 0;
    int found;
    HMODULE dll;
    SplashInit_t splashInit;
    SplashLoadMemory_t splashLoadMemory;
    SplashSetFileJarName_t splashSetFileJarName;
    SplashSetScaleFactor_t splashSetScaleFactor;

    if (!zipReadEntry(jarPath, "META-INF/MANIFEST.MF", &manifest, &size)) {
        return;
    }
    found = manifestValue(manifest, size, SPLASH_KEY, splashImage, sizeof(splashImage));
    HeapFree(GetProcessHeap(), 0, manifest);
    if (!found ||!joinPath(buf, MAX_LONG_PATH, jreBin, L"splashscreen.dll") || (dll = LoadLibraryW(buf)) == NULL) {
        return;
    }
    splashInit = (SplashInit_t) (void (*)(void)) GetProcAddress(dll, "SplashInit");
    splashLoadMemory = (SplashLoadMemory_t) (void (*)(void)) GetProcAddress(dll, "SplashLoadMemory");
    splashSetFileJarName = (SplashSetFileJarName_t) (void (*)(void)) GetProcAddress(dll, "SplashSetFileJarName");
    splashSetScaleFactor = (SplashSetScaleFactor_t) (void (*)(void)) GetProcAddress(dll, "SplashSetScaleFactor");
    splashClose = (SplashClose_t) (void (*)(void)) GetProcAddress(dll, "SplashClose");
    if (splashInit == NULL || splashLoadMemory == NULL || splashSetFileJarName == NULL
            || splashSetScaleFactor == NULL) {
        return;
    }

    /* the Czech UI's own image first, then the manifest's, each for the screen's scale */
    if (uiLanguage == UI_CZECH
            && insertSuffix(czechSplashImage, sizeof(czechSplashImage), splashImage, CZECH_SPLASH_SUFFIX)) {
        bases[baseCount++] = czechSplashImage;
    }
    bases[baseCount++] = splashImage;
    if (!readSplash(jarPath, bases, baseCount, screenScale(), &image, &size, &scale, &base)) {
        return;
    }
    splashInit();
    splashSetScaleFactor(scale);
    splashLoadMemory(image, (int) size);
    splashSetFileJarName(bases[base], ansiJar);
    HeapFree(GetProcessHeap(), 0, image);
}

/* Throwable.toString() of the pending Java exception, into message */
static void describeException(JNIEnv *env)
{
    jthrowable ex = (*env)->ExceptionOccurred(env);
    jclass cls;
    jmethodID toString;
    jstring text;
    (*env)->ExceptionClear(env);
    _snwprintf(message, MAX_LONG_PATH, L"%ls", texts->unknownException);
    if (ex == NULL || (cls = (*env)->GetObjectClass(env, ex)) == NULL
            || (toString = (*env)->GetMethodID(env, cls, "toString", "()Ljava/lang/String;")) == NULL
            || (text = (jstring) (*env)->CallObjectMethod(env, ex, toString)) == NULL) {
        (*env)->ExceptionClear(env);
        return;
    }
    {
        const jchar *chars = (*env)->GetStringChars(env, text, NULL);
        jsize len = (*env)->GetStringLength(env, text);
        _snwprintf(message, MAX_LONG_PATH, L"%.*ls", (int) len, (const wchar_t *) chars);
        message[MAX_LONG_PATH - 1] = L'\0';
        (*env)->ReleaseStringChars(env, text, chars);
    }
}

/* creates the JVM and runs the jar's main class, as java.exe's JavaMain does; NO_JVM when there is no JVM */
static DWORD WINAPI javaMain(LPVOID unused)
{
    JavaVM *vm = NULL;
    JNIEnv *env = NULL;
    JavaVMInitArgs vmArgs;
    JavaVMOption options[4];
    int n = 0;
    int argc = 0;
    int i;
    wchar_t **argv;
    jclass helper;
    jclass mainClass;
    jclass stringClass;
    jmethodID mid;
    jobjectArray mainArgs;
    DWORD result = 0;
    (void) unused;

    options[n++].optionString = optClassPath;
    if (optArgs[0]) {
        options[n++].optionString = optArgs;
    }
    options[n++].optionString = optCommand;
    options[n++].optionString = "-Dsun.java.launcher=SUN_STANDARD";
    for (i = 0; i < n; i++) {
        options[i].extraInfo = NULL;
    }
    vmArgs.version = JNI_VERSION_10;
    vmArgs.nOptions = n;
    vmArgs.options = options;
    vmArgs.ignoreUnrecognized = JNI_FALSE;
    if (createJavaVM(&vm, (void **) &env, &vmArgs) != JNI_OK) {
        return NO_JVM;
    }

    /* the jar's Main-Class (and its Class-Path), checked the way java.exe does it; 2 = LM_JAR */
    helper = (*env)->FindClass(env, "sun/launcher/LauncherHelper");
    mid = helper ? (*env)->GetStaticMethodID(env, helper, "checkAndLoadMain",
            "(ZILjava/lang/String;)Ljava/lang/Class;") : NULL;
    mainClass = mid ? (jclass) (*env)->CallStaticObjectMethod(env, helper, mid, JNI_TRUE, 2,
            (*env)->NewString(env, (const jchar *) jarForJava, (jsize) wcslen(jarForJava))) : NULL;
    mid = mainClass ? (*env)->GetStaticMethodID(env, mainClass, "main", "([Ljava/lang/String;)V") : NULL;
    if (mid == NULL) {
        describeException(env);
        MessageBoxW(NULL, message, texts->cantStartTitle, MB_OK | MB_ICONERROR);
        ExitProcess(2);
    }

    /* the arguments exactly as Windows gave them (UTF-16), not through the ANSI code page */
    argv = CommandLineToArgvW(GetCommandLineW(), &argc);
    stringClass = (*env)->FindClass(env, "java/lang/String");
    mainArgs = (*env)->NewObjectArray(env, argc > 1 ? argc - 1 : 0, stringClass, NULL);
    for (i = 1; argv != NULL && mainArgs != NULL && i < argc; i++) {
        (*env)->SetObjectArrayElement(env, mainArgs, i - 1,
                (*env)->NewString(env, (const jchar *) argv[i], (jsize) wcslen(argv[i])));
    }
    if (argv != NULL) {
        LocalFree(argv);
    }

    (*env)->CallStaticVoidMethod(env, mainClass, mid, mainArgs);
    if ((*env)->ExceptionCheck(env)) {
        describeException(env);
        MessageBoxW(NULL, message, texts->exceptionTitle, MB_OK | MB_ICONERROR);
        result = 4;
    }
    /* as java.exe: detach, then DestroyJavaVM waits until the last non-daemon thread (the GUI) ends */
    (*vm)->DetachCurrentThread(vm);
    (*vm)->DestroyJavaVM(vm);
    return result;
}

/*
 * Runs psdiagram.jar inside this process with the bundled Java of dir (the caller checked that jre\ is
 * ANSI-safe or the code page is UTF-8). Returns 0, having changed nothing, when the JVM can't be loaded or
 * created (e.g. a 64-bit jre\); then the caller starts javaw. Otherwise returns 1 when Java has ended, with its
 * exit code in *exitCode.
 */
static int runInProcess(const wchar_t *dir, DWORD *exitCode)
{
    HMODULE jvm;
    HANDLE thread;
    int relativeJar;

    if (!joinPath(jreBin, MAX_LONG_PATH, dir, L"jre\\bin")
            || !joinPath(jvmPath, MAX_LONG_PATH, jreBin, L"client\\jvm.dll")
            || (!fileExists(jvmPath) && !joinPath(jvmPath, MAX_LONG_PATH, jreBin, L"server\\jvm.dll"))
            || !fileExists(jvmPath)) {
        return 0;
    }
    /* jre\bin on the DLL search path: jvm.dll needs the C runtime from there (on Windows 7/8 without the UCRT
       update also the api-ms-win-*.dll), which java.exe finds because it lives in that folder itself */
    SetDllDirectoryW(jreBin);
    if (joinPath(buf, MAX_LONG_PATH, jreBin, L"vcruntime140.dll")) {
        LoadLibraryW(buf);
    }
    jvm = LoadLibraryExW(jvmPath, NULL, LOAD_WITH_ALTERED_SEARCH_PATH);
    createJavaVM = jvm ? (CreateJavaVM_t) (void (*)(void)) GetProcAddress(jvm, "JNI_CreateJavaVM") : NULL;
    if (createJavaVM == NULL) {
        SetDllDirectoryW(NULL);
        return 0;
    }

    /* the arguments for -Dpsdiagram.args, made absolute before the working directory may change */
    if (!encodeArguments(GetCommandLineW(), encodedArgs, MAX_LONG_PATH)
            || !jvmOption(optArgs, sizeof(optArgs), *encodedArgs ? "-Dpsdiagram.args=" : "", encodedArgs)) {
        failWithError(ERROR_FILENAME_EXCED_RANGE, L"-Dpsdiagram.args");
    }
    /* the long form decides: Java expands 8.3 short names before using a path */
    toLongPath(jarPath, longJar, MAX_LONG_PATH);
    relativeJar = !isAnsiSafe(longJar);
    jarForJava = jarPath;
    if (relativeJar) {
        if (!SetCurrentDirectoryW(dir)) {
            failWithError(GetLastError(), dir);
        }
        jarForJava = wcsrchr(jarPath, L'\\') + 1;
    }
    if (!jvmOption(ansiJar, sizeof(ansiJar), "", jarForJava)
            || !jvmOption(optClassPath, sizeof(optClassPath), "-Djava.class.path=", jarForJava)
            || !jvmOption(optCommand, sizeof(optCommand), "-Dsun.java.command=", jarForJava)) {
        failWithError(ERROR_FILENAME_EXCED_RANGE, jarForJava);
    }

    showSplash();

    /* the JVM runs on a new thread with a known stack size, as in java.exe */
    thread = CreateThread(NULL, JAVA_THREAD_STACK, javaMain, NULL, STACK_SIZE_PARAM_IS_A_RESERVATION, NULL);
    if (thread == NULL) {
        failWithError(GetLastError(), L"CreateThread");
    }
    WaitForSingleObject(thread, INFINITE);
    GetExitCodeThread(thread, exitCode);
    CloseHandle(thread);
    if (*exitCode == NO_JVM) {
        if (splashClose != NULL) {
            splashClose();
        }
        if (relativeJar) {
            SetCurrentDirectoryW(currentDir);
        }
        SetDllDirectoryW(NULL);
        return 0;
    }
    return 1;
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

    uiLanguage = readUiLanguage();
    texts = uiLanguage == UI_ENGLISH ? &ENGLISH_TEXTS : &CZECH_TEXTS;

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
            /* launch through own JRE: inside this process, else (no usable jvm.dll) through its javaw */
            DWORD exitCode = 0;
            failOnNonAnsiJava(javaw, 0);
            if (runInProcess(pathToUse, &exitCode)) {
                return (int) exitCode;
            }
            startJavaw(javaw, pathToUse, 0, args);
        } else if ((len = GetEnvironmentVariableW(L"JAVA_HOME", javaHome, MAX_LONG_PATH)) > 0
                && len < MAX_LONG_PATH
                && joinPath(javaw, MAX_LONG_PATH, javaHome, L"bin\\javaw.exe") && fileExists(javaw)) {
            /* launch through local JRE */
            startJavaw(javaw, pathToUse, 1, args);
        } else {
            /* just try to launch it anyway */
            HINSTANCE result;
            MessageBoxW(NULL, texts->noJre, texts->noJreTitle, MB_OK | MB_ICONWARNING);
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
        _snwprintf(message, MAX_LONG_PATH, texts->noJar, PSDIAGRAM_FILE, buf);
        message[MAX_LONG_PATH - 1] = L'\0';
        MessageBoxW(NULL, message, texts->noJarTitle, MB_OK | MB_ICONERROR);
        return 1;
    }

    return 0;
}

#endif /* LAUNCHER_NO_MAIN */
