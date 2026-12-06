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

    /* the English UI */
    texts = &ENGLISH_TEXTS;
    _snwprintf(quoted, 4, L"\x201C%lc\x201D", c);
    CHECK(nonAnsiJavaMessage(out, 1024, path, 0));
    CHECK(contains(out, quoted) && contains(out, path));
    CHECK(contains(out, L"Please move the PS\x00A0" L"Diagram folder") && !contains(out, L"JAVA_HOME"));
    CHECK(nonAnsiJavaMessage(out, 1024, path, 1));
    CHECK(contains(out, quoted) && contains(out, L"Please point JAVA_HOME") && !contains(out, L"Please move"));
    texts = &CZECH_TEXTS;
}

static void testTexts(void)
{
    const wchar_t *const *cs = (const wchar_t *const *) &CZECH_TEXTS;
    const wchar_t *const *en = (const wchar_t *const *) &ENGLISH_TEXTS;
    size_t i;
    /* every message in both languages */
    for (i = 0; i < sizeof(Texts) / sizeof(const wchar_t *); i++) {
        CHECK(cs[i] != NULL && *cs[i] && en[i] != NULL && *en[i]);
    }
    CHECK(contains(CZECH_TEXTS.noJar, L"nebyl nalezen") && contains(ENGLISH_TEXTS.noJar, L"wasn't found"));
}

static void testSettingsLanguage(void)
{
    const char *en = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\r\n<settings>\r\n    <uiScale>1.5</uiScale>\r\n"
            "    <language>en</language>\r\n</settings>\r\n";
    const char *cs = "<settings><language> cs </language></settings>";
    const char *none = "<settings><uiScale>1.5</uiScale></settings>";
    const char *other = "<settings><language>de</language></settings>";
    const char *longer = "<settings><languages>en</languages></settings>";
    CHECK(settingsLanguage(en, (unsigned long) strlen(en)) == UI_ENGLISH);
    CHECK(settingsLanguage(cs, (unsigned long) strlen(cs)) == UI_CZECH);
    CHECK(settingsLanguage(none, (unsigned long) strlen(none)) == -1);
    CHECK(settingsLanguage(other, (unsigned long) strlen(other)) == -1);
    CHECK(settingsLanguage(longer, (unsigned long) strlen(longer)) == -1);
    CHECK(settingsLanguage("", 0) == -1);
}

static void testSystemLanguage(void)
{
    CHECK(systemLanguage(MAKELANGID(LANG_CZECH, SUBLANG_DEFAULT)) == UI_CZECH);
    CHECK(systemLanguage(MAKELANGID(LANG_SLOVAK, SUBLANG_DEFAULT)) == UI_CZECH);
    CHECK(systemLanguage(MAKELANGID(LANG_ENGLISH, SUBLANG_ENGLISH_US)) == UI_ENGLISH);
    CHECK(systemLanguage(MAKELANGID(LANG_GERMAN, SUBLANG_GERMAN)) == UI_ENGLISH);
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

static void testCrc32(void)
{
    CHECK(crc32((const unsigned char *) "123456789", 9) == 0xCBF43926UL); /* the standard check value */
    CHECK(crc32((const unsigned char *) "", 0) == 0);
}

/* a whole file into a new HeapAlloc block, or NULL */
static unsigned char *readWholeFile(const wchar_t *path, unsigned long *size)
{
    HANDLE f = CreateFileW(path, GENERIC_READ, FILE_SHARE_READ, NULL, OPEN_EXISTING, 0, NULL);
    unsigned char *data = NULL;
    DWORD read = 0;
    if (f == INVALID_HANDLE_VALUE) {
        return NULL;
    }
    *size = GetFileSize(f, NULL);
    data = (unsigned char *) HeapAlloc(GetProcessHeap(), 0, *size ? *size : 1);
    if (data == NULL || !ReadFile(f, data, *size, &read, NULL) || read != *size) {
        CloseHandle(f);
        return NULL;
    }
    CloseHandle(f);
    return data;
}

/* jarDir (from build.ps1 -Test): deflated.jar and stored.jar holding content\img\splash*.png (the "_cs" ones too) */
static void testZipReadEntry(const wchar_t *jarDir)
{
    static const char *names[] = {"splash.png", "splash@125pct.png", "splash@150pct.png", "splash@175pct.png",
        "splash@2x.png", "splash@225pct.png", "splash@250pct.png", "splash@3x.png", "splash@350pct.png",
        "splash@4x.png"};
    static const wchar_t *jars[] = {L"deflated.jar", L"stored.jar"};
    wchar_t jar[MAX_PATH];
    wchar_t file[MAX_PATH];
    char entry[64];
    unsigned char *data;
    unsigned char *expected;
    unsigned long size;
    unsigned long expectedSize;
    char value[64];
    size_t i;
    size_t j;

    for (j = 0; j < 2; j++) {
        _snwprintf(jar, MAX_PATH, L"%ls\\%ls", jarDir, jars[j]);
        for (i = 0; i < sizeof(names) / sizeof(names[0]); i++) {
            _snprintf(entry, 64, "img/%s", names[i]);
            _snwprintf(file, MAX_PATH, L"%ls\\content\\img\\%hs", jarDir, names[i]);
            expectedSize = 0;
            expected = readWholeFile(file, &expectedSize);
            CHECK(expected != NULL);
            CHECK(zipReadEntry(jar, entry, &data, &size));
            CHECK(data != NULL && expected != NULL && size == expectedSize && memcmp(data, expected, size) == 0);
            if (data != NULL) {
                HeapFree(GetProcessHeap(), 0, data);
            }
            if (expected != NULL) {
                HeapFree(GetProcessHeap(), 0, expected);
            }
        }
        /* the manifest the jar tool wrote, with our attribute */
        CHECK(zipReadEntry(jar, "META-INF/MANIFEST.MF", &data, &size));
        CHECK(data != NULL && manifestValue(data, size, "SplashScreen-Image", value, sizeof(value))
                && strcmp(value, "img/splash.png") == 0);
        if (data != NULL) {
            HeapFree(GetProcessHeap(), 0, data);
        }
        /* missing entry: nothing allocated */
        CHECK(!zipReadEntry(jar, "img/splash@110pct.png", &data, &size) && data == NULL && size == 0);
        CHECK(!zipReadEntry(jar, "img/", &data, &size) || size == 0);
    }
    /* a missing file, and a file that isn't a zip */
    CHECK(!zipReadEntry(L"C:\\psd-no-such-folder\\psdiagram.jar", "a", &data, &size));
    _snwprintf(file, MAX_PATH, L"%ls\\content\\img\\splash.png", jarDir);
    CHECK(!zipReadEntry(file, "img/splash.png", &data, &size));
}

/* whether data[0..size) is the content of the test image content\img\<name> in jarDir */
static int sameAsImage(const wchar_t *jarDir, const char *name, const unsigned char *data, unsigned long size)
{
    wchar_t file[MAX_PATH];
    unsigned long expectedSize = 0;
    unsigned char *expected;
    int same;
    _snwprintf(file, MAX_PATH, L"%ls\\content\\img\\%hs", jarDir, name);
    expected = readWholeFile(file, &expectedSize);
    same = expected != NULL && data != NULL && size == expectedSize && memcmp(data, expected, size) == 0;
    if (expected != NULL) {
        HeapFree(GetProcessHeap(), 0, expected);
    }
    return same;
}

/* jarDir (from build.ps1 -Test): deflated.jar with every splash image, nocs.jar without the "_cs" ones */
static void testReadSplash(const wchar_t *jarDir)
{
    static const char *czech[] = {"img/splash_cs.png", "img/splash.png"};
    static const char *english[] = {"img/splash.png"};
    static const char *missing[] = {"img/none.png"};
    wchar_t jar[MAX_PATH];
    wchar_t noCzechJar[MAX_PATH];
    unsigned char *data;
    unsigned long size;
    float scale;
    int base;
    char name[64];

    _snwprintf(jar, MAX_PATH, L"%ls\\deflated.jar", jarDir);
    _snwprintf(noCzechJar, MAX_PATH, L"%ls\\nocs.jar", jarDir);
    CHECK(insertSuffix(name, sizeof(name), "img/splash.png", CZECH_SPLASH_SUFFIX)
            && strcmp(name, "img/splash_cs.png") == 0);

    /* Czech UI: its own image, at the screen's scale and at 100 % */
    CHECK(readSplash(jar, czech, 2, 1.5f, &data, &size, &scale, &base));
    CHECK(base == 0 && scale == 1.5f && sameAsImage(jarDir, "splash_cs@150pct.png", data, size));
    HeapFree(GetProcessHeap(), 0, data);
    CHECK(readSplash(jar, czech, 2, 1.0f, &data, &size, &scale, &base));
    CHECK(base == 0 && scale == 1.0f && sameAsImage(jarDir, "splash_cs.png", data, size));
    HeapFree(GetProcessHeap(), 0, data);

    /* English UI: the manifest's image */
    CHECK(readSplash(jar, english, 1, 2.0f, &data, &size, &scale, &base));
    CHECK(base == 0 && scale == 2.0f && sameAsImage(jarDir, "splash@2x.png", data, size));
    HeapFree(GetProcessHeap(), 0, data);

    /* Czech UI with a jar without the "_cs" images: the manifest's image */
    CHECK(readSplash(noCzechJar, czech, 2, 1.5f, &data, &size, &scale, &base));
    CHECK(base == 1 && scale == 1.5f && sameAsImage(jarDir, "splash@150pct.png", data, size));
    HeapFree(GetProcessHeap(), 0, data);

    /* no image at all */
    CHECK(!readSplash(jar, missing, 1, 1.5f, &data, &size, &scale, &base) && data == NULL);
}

static void testManifestValue(void)
{
    char out[64];
    const char *crlf = "Manifest-Version: 1.0\r\nMain-Class: cz.Main\r\nSplashScreen-Image: img/splash.png\r\n\r\n";
    const char *lf = "Manifest-Version: 1.0\nsplashscreen-image: img/s.png\n";
    /* a value wrapped at 72 bytes continues on lines starting with a space */
    const char *wrapped = "Manifest-Version: 1.0\r\nSplashScreen-Image: img/a-very-long-folder-name/and-a-lon\r\n"
            " g-file-name.png\r\nBuild-Number: 5\r\n";
    /* only the main section counts, and a continuation line is never an attribute */
    const char *section = "Manifest-Version: 1.0\r\nX: y\r\n SplashScreen-Image: no\r\n\r\nName: a\r\n"
            "SplashScreen-Image: no.png\r\n";

    CHECK(manifestValue((const unsigned char *) crlf, (unsigned long) strlen(crlf), "SplashScreen-Image", out, 64)
            && strcmp(out, "img/splash.png") == 0);
    CHECK(manifestValue((const unsigned char *) lf, (unsigned long) strlen(lf), "SplashScreen-Image", out, 64)
            && strcmp(out, "img/s.png") == 0);
    CHECK(manifestValue((const unsigned char *) wrapped, (unsigned long) strlen(wrapped), "SplashScreen-Image",
            out, 64) && strcmp(out, "img/a-very-long-folder-name/and-a-long-file-name.png") == 0);
    CHECK(!manifestValue((const unsigned char *) section, (unsigned long) strlen(section), "SplashScreen-Image",
            out, 64));
    CHECK(!manifestValue((const unsigned char *) crlf, (unsigned long) strlen(crlf), "Splash", out, 64));
    /* doesn't fit */
    CHECK(!manifestValue((const unsigned char *) crlf, (unsigned long) strlen(crlf), "SplashScreen-Image", out, 8));
}

static void testScaleSuffix(void)
{
    char out[32];
    CHECK(!scaleSuffix(1.0f, 0, out, 32) && !scaleSuffix(1.0f, 1, out, 32));
    CHECK(!scaleSuffix(0.75f, 0, out, 32));
    CHECK(scaleSuffix(120.0f / 96, 0, out, 32) && strcmp(out, "@125pct") == 0);
    CHECK(!scaleSuffix(120.0f / 96, 1, out, 32));
    CHECK(scaleSuffix(144.0f / 96, 0, out, 32) && strcmp(out, "@150pct") == 0);
    CHECK(scaleSuffix(168.0f / 96, 0, out, 32) && strcmp(out, "@175pct") == 0);
    CHECK(scaleSuffix(2.0f, 0, out, 32) && strcmp(out, "@200pct") == 0);
    CHECK(scaleSuffix(2.0f, 1, out, 32) && strcmp(out, "@2x") == 0);
    CHECK(scaleSuffix(2.5f, 0, out, 32) && strcmp(out, "@250pct") == 0);
    CHECK(!scaleSuffix(2.5f, 1, out, 32));
    CHECK(scaleSuffix(3.0f, 1, out, 32) && strcmp(out, "@3x") == 0);
    CHECK(!scaleSuffix(1.5f, 0, out, 4));
}

static void testSplashScales(void)
{
    float s[MAX_SPLASH_SCALES];
    int n;
    int i;

    /* 100 %: the image itself first, then upwards */
    n = splashScales(1.0f, s, MAX_SPLASH_SCALES);
    CHECK(n == 17 && s[0] == 1.0f && s[1] == 1.25f && s[2] == 1.5f && s[16] == 5.0f);

    /* 150 %: its own variant, then 175 % before 125 % (equally near: the larger first), then 200 %, 100 % */
    n = splashScales(1.5f, s, MAX_SPLASH_SCALES);
    CHECK(n == 17 && s[0] == 1.5f && s[1] == 1.75f && s[2] == 1.25f && s[3] == 2.0f && s[4] == 1.0f);

    /* a custom 110 %: its own name first (java.exe's @110pct), then 100 %, 125 %; (float) because x87 keeps a
       float literal in long double precision under -std=c99 */
    n = splashScales(1.1f, s, MAX_SPLASH_SCALES);
    CHECK(n == 18 && s[0] == (float) 1.1f && s[1] == 1.0f && s[2] == 1.25f && s[3] == 1.5f);

    /* 137.5 %: 125 % and 150 % equally near: 150 % first */
    n = splashScales(1.375f, s, MAX_SPLASH_SCALES);
    CHECK(s[0] == 1.375f && s[1] == 1.5f && s[2] == 1.25f);

    /* above the usual range: from 500 % down */
    n = splashScales(6.0f, s, MAX_SPLASH_SCALES);
    CHECK(s[0] == 6.0f && s[1] == 5.0f && s[2] == 4.75f && s[n - 1] == 1.0f);

    /* every usual scale once, and the image itself always among them */
    for (i = 0, n = splashScales(2.0f, s, MAX_SPLASH_SCALES); i < n; i++) {
        int j;
        for (j = i + 1; j < n; j++) {
            CHECK(s[i] != s[j]);
        }
    }
    CHECK(n == 17 && s[0] == 2.0f && s[n - 1] == 5.0f);

    /* a short buffer gets the nearest ones */
    CHECK(splashScales(2.0f, s, 3) == 3 && s[0] == 2.0f && s[1] == 2.25f && s[2] == 1.75f);
}

static void testInsertSuffix(void)
{
    char out[64];
    CHECK(insertSuffix(out, 64, "img/splash.png", "@2x") && strcmp(out, "img/splash@2x.png") == 0);
    CHECK(insertSuffix(out, 64, "img/splash.png", "@150pct") && strcmp(out, "img/splash@150pct.png") == 0);
    /* no extension: the dot of a folder doesn't count */
    CHECK(insertSuffix(out, 64, "img.d/splash", "@2x") && strcmp(out, "img.d/splash@2x") == 0);
    CHECK(!insertSuffix(out, 8, "img/splash.png", "@2x"));
}

static void testJvmOption(void)
{
    char out[64];
    CHECK(jvmOption(out, 64, "-Djava.class.path=", L"C:\\PS Diagram\\psdiagram.jar")
            && strcmp(out, "-Djava.class.path=C:\\PS Diagram\\psdiagram.jar") == 0);
    CHECK(jvmOption(out, 64, "", L"psdiagram.jar") && strcmp(out, "psdiagram.jar") == 0);
    CHECK(jvmOption(out, 64, "-Dpsdiagram.args=", L"") && strcmp(out, "-Dpsdiagram.args=") == 0);
    if (GetACP() == CP_UTF8) {
        /* under activeCodePage the value is UTF-8 */
        CHECK(jvmOption(out, 64, "-Dx=", L"Bar\x010D" L"a") && strcmp(out, "-Dx=Bar\xC4\x8D" "a") == 0);
    }
    /* doesn't fit */
    CHECK(!jvmOption(out, 8, "-Djava.class.path=", L"x"));
    CHECK(!jvmOption(out, 20, "-Djava.class.path=", L"psdiagram.jar"));
}

int wmain(int argc, wchar_t **argv)
{
    testCrc32();
    testManifestValue();
    testScaleSuffix();
    testSplashScales();
    testInsertSuffix();
    testJvmOption();
    if (argc > 1) {
        testZipReadEntry(argv[1]);
        testReadSplash(argv[1]);
    } else {
        printf("note: no test jar folder given, zipReadEntry and readSplash not tested (build.ps1 -Test passes it)\n");
    }
    testTexts();
    testSettingsLanguage();
    testSystemLanguage();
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
