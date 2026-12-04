/*
 * Unit tests of launcher.c's helper functions (wWinMain is left out by LAUNCHER_NO_MAIN).
 * Built and run by ..\build.ps1 -Test; exit code 0 = all passed. Never part of dist\.
 */
#define LAUNCHER_NO_MAIN
#include "../launcher.c"

#include <stdio.h>

static int failures = 0;

#define CHECK(cond) check((cond), #cond, __LINE__)

static void check(int ok, const char *what, int line)
{
    if (!ok) {
        failures++;
        printf("FAIL line %d: %s\n", line, what);
    }
}

static int equals(const wchar_t *a, const wchar_t *b)
{
    return wcscmp(a, b) == 0;
}

/* a character the current ANSI code page can't express, or 0 */
static wchar_t nonAnsiChar(void)
{
    static const wchar_t candidates[] = {0x010D /* č */, 0x00F8 /* ø */, 0x03BB /* λ */, 0x4E2D /* 中 */};
    size_t i;
    for (i = 0; i < sizeof(candidates) / sizeof(candidates[0]); i++) {
        wchar_t s[2] = {candidates[i], 0};
        BOOL usedDefault = FALSE;
        WideCharToMultiByte(CP_ACP, WC_NO_BEST_FIT_CHARS, s, -1, NULL, 0, NULL, &usedDefault);
        if (usedDefault) {
            return candidates[i];
        }
    }
    return 0;
}

static void testAnsiSafe(void)
{
    wchar_t c = nonAnsiChar();
    CHECK(isAnsiSafe(L"C:\\Users\\mira\\PS Diagram\\psdiagram.jar"));
    CHECK(isAnsiSafe(L""));
    if (GetACP() == 1252) {
        /* the PC from issue #4: á is in the code page, č is not (javaw read "Barca"/"Bar?a") */
        CHECK(isAnsiSafe(L"C:\\Users\\Plassov\x00E1"));
        CHECK(!isAnsiSafe(L"C:\\Users\\Bar\x010D" L"a Plassov\x00E1"));
    }
    if (c != 0) {
        wchar_t path[64];
        _snwprintf(path, 64, L"C:\\Users\\Bar%lca\\psdiagram.jar", c);
        CHECK(!isAnsiSafe(path));
    } else {
        CHECK(GetACP() == CP_UTF8); /* only a UTF-8 code page expresses all candidates */
    }
}

static void testFirstNonAnsiChar(void)
{
    wchar_t c = nonAnsiChar();
    wchar_t path[64];
    CHECK(firstNonAnsiChar(L"C:\\Users\\mira\\PS Diagram\\jre\\bin\\javaw.exe") == -1);
    CHECK(firstNonAnsiChar(L"") == -1);
    if (c != 0) {
        /* the Java of the PC from issue #4: C:\Users\Bar<c>a Plassova\Desktop\PSDiagram\jre\bin\javaw.exe */
        _snwprintf(path, 64, L"C:\\Users\\Bar%lca\\jre\\bin\\javaw.exe", c);
        CHECK(firstNonAnsiChar(path) == 12);
    }
    if (GetACP() != CP_UTF8) {
        /* U+1F600, a surrogate pair, is in no ANSI code page; its index is that of the first half */
        CHECK(firstNonAnsiChar(L"C:\\a\xD83D\xDE00" L"b") == 4);
    }
}

static void testBase64url(void)
{
    wchar_t out[64];
    /* RFC 4648 test vectors, base64url without padding */
    CHECK(base64url((const unsigned char *) "", 0, out, 64) && equals(out, L""));
    CHECK(base64url((const unsigned char *) "f", 1, out, 64) && equals(out, L"Zg"));
    CHECK(base64url((const unsigned char *) "fo", 2, out, 64) && equals(out, L"Zm8"));
    CHECK(base64url((const unsigned char *) "foo", 3, out, 64) && equals(out, L"Zm9v"));
    CHECK(base64url((const unsigned char *) "foob", 4, out, 64) && equals(out, L"Zm9vYg"));
    CHECK(base64url((const unsigned char *) "fooba", 5, out, 64) && equals(out, L"Zm9vYmE"));
    CHECK(base64url((const unsigned char *) "foobar", 6, out, 64) && equals(out, L"Zm9vYmFy"));
    /* the url alphabet: 0xFB 0xFF -> "-_8" (standard base64 would be "+/8") */
    CHECK(base64url((const unsigned char *) "\xFB\xFF", 2, out, 64) && equals(out, L"-_8"));
    /* doesn't fit */
    CHECK(!base64url((const unsigned char *) "foobar", 6, out, 4));
}

static void testEncodeArguments(void)
{
    wchar_t out[256];
    /* "C:\Bar<č>a\sou<č>et.psdiagram" -u, as UTF-8 joined by \n, base64url (Java: LaunchArgs.encode) */
    CHECK(encodeArguments(L"\"PS Diagram.exe\" \"C:\\Bar\x010D" L"a\\sou\x010D" L"et.psdiagram\" -u", out, 256));
    CHECK(equals(out, L"QzpcQmFyxI1hXHNvdcSNZXQucHNkaWFncmFtCi11"));
    /* no arguments */
    CHECK(encodeArguments(L"\"PS Diagram.exe\"", out, 256) && equals(out, L""));
    CHECK(encodeArguments(L"\"PS Diagram.exe\"   ", out, 256) && equals(out, L""));
    /* doesn't fit */
    CHECK(!encodeArguments(L"x.exe a-long-argument-that-does-not-fit", out, 8));
}

static void testEncodeArgumentsMakesExistingFilesAbsolute(void)
{
    wchar_t dir[MAX_PATH];
    wchar_t file[MAX_PATH];
    wchar_t expected[MAX_PATH];
    wchar_t out[512];
    wchar_t back[512];
    char utf8[512];
    int n;
    DWORD len;
    HANDLE h;

    /* a file with a non-ANSI name in a fresh folder, given relative to the current directory */
    GetTempPathW(MAX_PATH, dir);
    _snwprintf(file, MAX_PATH, L"%lspsd-launcher-test-%lu", dir, (unsigned long) GetCurrentProcessId());
    CreateDirectoryW(file, NULL);
    SetCurrentDirectoryW(file);
    h = CreateFileW(L"sou\x010D" L"et.psdiagram", GENERIC_WRITE, 0, NULL, CREATE_ALWAYS, 0, NULL);
    CHECK(h != INVALID_HANDLE_VALUE);
    CloseHandle(h);
    len = GetFullPathNameW(L"sou\x010D" L"et.psdiagram", MAX_PATH, expected, NULL);
    CHECK(len > 0 && len < MAX_PATH);
    wcscat(expected, L"\n-updated\nmissing.psdiagram");

    CHECK(encodeArguments(L"x.exe sou\x010D" L"et.psdiagram -updated missing.psdiagram", out, 512));
    /* decode by hand: re-encode the expected text and compare */
    n = WideCharToMultiByte(CP_UTF8, 0, expected, -1, utf8, 512, NULL, NULL);
    CHECK(n > 0 && base64url((const unsigned char *) utf8, (size_t) (n - 1), back, 512));
    CHECK(equals(out, back));

    DeleteFileW(L"sou\x010D" L"et.psdiagram");
    SetCurrentDirectoryW(dir);
    RemoveDirectoryW(file);
}

static void testBuildJavawCommand(void)
{
    wchar_t out[512];
    const wchar_t *jar = L"C:\\Users\\Bar\x010D" L"a\\PSDiagram\\psdiagram.jar";
    const wchar_t *jw = L"C:\\Users\\Bar\x010D" L"a\\PSDiagram\\jre\\bin\\javaw.exe";

    CHECK(buildJavawCommand(out, 512, jw, jar, 0, L"", L""));
    CHECK(equals(out, L"\"C:\\Users\\Bar\x010D" L"a\\PSDiagram\\jre\\bin\\javaw.exe\" -jar "
            L"\"C:\\Users\\Bar\x010D" L"a\\PSDiagram\\psdiagram.jar\""));

    CHECK(buildJavawCommand(out, 512, jw, jar, 1, L"QUJD", L"\"x y.psdiagram\""));
    CHECK(equals(out, L"\"C:\\Users\\Bar\x010D" L"a\\PSDiagram\\jre\\bin\\javaw.exe\" -Dpsdiagram.args=QUJD "
            L"-jar \"psdiagram.jar\" \"x y.psdiagram\""));

    CHECK(!buildJavawCommand(out, 16, jw, jar, 1, L"", L""));
}

static void testJoinPath(void)
{
    wchar_t out[64];
    CHECK(joinPath(out, 64, L"C:\\a", L"b.jar") && equals(out, L"C:\\a\\b.jar"));
    CHECK(joinPath(out, 64, L"C:\\", L"b.jar") && equals(out, L"C:\\b.jar"));
    CHECK(!joinPath(out, 4, L"C:\\a", L"b.jar"));
}

static void testArgumentsTail(void)
{
    CHECK(equals(argumentsTail(L"\"C:\\P D\\PS Diagram.exe\" \"a b\" c"), L"\"a b\" c"));
    CHECK(equals(argumentsTail(L"launcher.exe  x"), L"x"));
    CHECK(equals(argumentsTail(L"\"launcher.exe\""), L""));
}

static int contains(const wchar_t *s, const wchar_t *part)
{
    return wcsstr(s, part) != NULL;
}

static void testNonAnsiJavaMessage(void)
{
    wchar_t c = nonAnsiChar();
    wchar_t path[64];
    wchar_t quoted[4];
    wchar_t out[1024];

    CHECK(!nonAnsiJavaMessage(out, 1024, L"C:\\PS Diagram\\jre\\bin\\javaw.exe", 0));
    CHECK(!nonAnsiJavaMessage(out, 1024, L"C:\\Java\\bin\\javaw.exe", 1));
    if (c == 0) {
        return;
    }
    _snwprintf(path, 64, L"C:\\Users\\Bar%lca\\jre\\bin\\javaw.exe", c);
    _snwprintf(quoted, 4, L"\x201E%lc\x201C", c);

    /* bundled Java: move the PS Diagram folder */
    CHECK(nonAnsiJavaMessage(out, 1024, path, 0));
    CHECK(contains(out, quoted) && contains(out, path));
    CHECK(contains(out, L"Přesuňte prosím složku") && !contains(out, L"JAVA_HOME"));

    /* Java from JAVA_HOME: change JAVA_HOME */
    CHECK(nonAnsiJavaMessage(out, 1024, path, 1));
    CHECK(contains(out, quoted) && contains(out, path));
    CHECK(contains(out, L"Nastavte prosím JAVA_HOME") && !contains(out, L"Přesuňte"));

    /* a buffer too small still gives a terminated message */
    CHECK(nonAnsiJavaMessage(out, 8, path, 1) && wcslen(out) == 7);
}

static void testToLongPath(void)
{
    wchar_t c = nonAnsiChar();
    wchar_t temp[MAX_PATH];
    wchar_t longTemp[MAX_PATH];
    wchar_t dir[MAX_PATH];
    wchar_t shortDir[MAX_PATH];
    wchar_t out[MAX_PATH];
    DWORD len;

    /* a path that doesn't exist comes back unchanged */
    toLongPath(L"C:\\psd-no-such-folder\\JAVA~1\\javaw.exe", out, MAX_PATH);
    CHECK(equals(out, L"C:\\psd-no-such-folder\\JAVA~1\\javaw.exe"));

    if (c == 0) {
        return;
    }
    /* a non-ANSI folder with a long name, as the user folder from issue #4, reached through its 8.3 name */
    GetTempPathW(MAX_PATH, temp);
    len = GetLongPathNameW(temp, longTemp, MAX_PATH);
    CHECK(len > 0 && len < MAX_PATH);
    _snwprintf(dir, MAX_PATH, L"%lspsd-launcher-long-%lu Bar%lca Plassova", longTemp,
            (unsigned long) GetCurrentProcessId(), c);
    CHECK(CreateDirectoryW(dir, NULL));
    len = GetShortPathNameW(dir, shortDir, MAX_PATH);
    CHECK(len > 0 && len < MAX_PATH);
    if (equals(shortDir, dir)) {
        printf("note: no 8.3 names on the temp volume, toLongPath with a short name not tested\n");
    } else {
        CHECK(!isAnsiSafe(dir));
        toLongPath(shortDir, out, MAX_PATH);
        CHECK(equals(out, dir));
    }
    RemoveDirectoryW(dir);
}

int wmain(void)
{
    testAnsiSafe();
    testFirstNonAnsiChar();
    testBase64url();
    testEncodeArguments();
    testEncodeArgumentsMakesExistingFilesAbsolute();
    testBuildJavawCommand();
    testJoinPath();
    testArgumentsTail();
    testNonAnsiJavaMessage();
    testToLongPath();
    printf(failures ? "%d FAILED\n" : "all launcher tests passed\n", failures);
    return failures ? 1 : 0;
}
