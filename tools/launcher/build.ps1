# Builds dist\PS Diagram.exe (32-bit, runs on any Windows from 7 up, no .NET or other runtime needed).
# Reference toolchain (pinned, the exe bytes depend on it): WinLibs i686 MinGW-w64,
#   winlibs-i686-posix-dwarf-gcc-16.2.0-mingw-w64msvcrt-14.0.0-r2.zip
#   https://github.com/brechtsanders/winlibs_mingw/releases/tag/16.2.0posix-14.0.0-msvcrt-r2
#   sha256 f1fab67fbe6ed1b0a390d06db6af8b4f0ca25fceab4f51bac2a88af8b81a93ec
# The maintainer's dev setup installs it into ..\tools\mingw32 next to the repo (the default -MingwBin below).
# The JNI headers (jni.h, jni_md.h) come from a JDK 11 (-JdkHome; the dev setup's ..\tools\jdk11), whose jar tool
# also builds the test jars. puff\ is zlib's puff.c (contrib/puff of zlib 1.3.1), unchanged.
# The build is deterministic for one toolchain (no timestamps, no paths, no compiler ident), so a rebuild of
# unchanged sources gives the same bytes, in any folder. Rebuild and commit the exe only when the source changes,
# so the hash, and the reputation it builds with antivirus/SmartScreen, stays the same across releases.
# Usage: .\build.ps1 [-Check | -Test] [-MingwBin <dir with gcc.exe>] [-JdkHome <JDK 11>]
#   -Check: build into build\ and compare with dist\, don't overwrite
#   -Test:  build and run the unit tests (test\launcher_test.c) in build\test\; dist\ is not touched
param(
    [switch]$Check,
    [switch]$Test,
    [string]$MingwBin = $(if ($env:PSD_MINGW_BIN) { $env:PSD_MINGW_BIN } else { "$PSScriptRoot\..\..\..\tools\mingw32\bin" }),
    [string]$JdkHome = $(if ($env:PSD_JDK_HOME) { $env:PSD_JDK_HOME } else { "$PSScriptRoot\..\..\..\tools\jdk11" })
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not (Test-Path "$MingwBin\gcc.exe")) { throw "gcc.exe not found in $MingwBin (pass -MingwBin or set PSD_MINGW_BIN)" }
if (-not (Test-Path "$JdkHome\include\jni.h")) { throw "jni.h not found in $JdkHome\include (pass -JdkHome or set PSD_JDK_HOME)" }
$env:PATH = "$MingwBin;$env:PATH"   # gcc runs as, ld etc. from its own bin
$jni = @("-I$JdkHome\include", "-I$JdkHome\include\win32")
$out = 'dist\PS Diagram.exe'

if ($Test) {
    # test jars: the app's splash images (the Czech UI's "_cs" ones too), once deflated and once stored, with a
    # SplashScreen-Image manifest
    $t = "$PSScriptRoot\build\test"
    if (Test-Path "$t\jar") { Remove-Item -Recurse -Force "$t\jar" }
    New-Item -ItemType Directory -Force "$t\jar\content\img" | Out-Null
    Copy-Item "$PSScriptRoot\..\..\src\main\resources\img\splash*.png" "$t\jar\content\img\"
    [IO.File]::WriteAllText("$t\jar\manifest.txt", "SplashScreen-Image: img/splash.png`r`n")
    & "$JdkHome\bin\jar.exe" --create --file "$t\jar\deflated.jar" --manifest "$t\jar\manifest.txt" -C "$t\jar\content" .
    if ($LASTEXITCODE) { throw 'building the deflated test jar failed' }
    & "$JdkHome\bin\jar.exe" --create --no-compress --file "$t\jar\stored.jar" --manifest "$t\jar\manifest.txt" -C "$t\jar\content" .
    if ($LASTEXITCODE) { throw 'building the stored test jar failed' }
    # and one without the Czech UI's "_cs" images
    New-Item -ItemType Directory -Force "$t\jar\nocs\img" | Out-Null
    Copy-Item "$t\jar\content\img\splash*.png" "$t\jar\nocs\img\" -Exclude 'splash_cs*'
    & "$JdkHome\bin\jar.exe" --create --file "$t\jar\nocs.jar" --manifest "$t\jar\manifest.txt" -C "$t\jar\nocs" .
    if ($LASTEXITCODE) { throw 'building the test jar without the Czech images failed' }
    # -Wno-unused-variable: the buffers of wWinMain, which LAUNCHER_NO_MAIN leaves out
    & gcc.exe -std=c99 -O2 -Wall -Wextra -Werror -Wno-unused-variable -municode -mconsole @jni `
        -o build\test\launcher_test.exe test\launcher_test.c puff\puff.c -lshell32
    if ($LASTEXITCODE) { throw 'compiling the tests failed' }
    & build\test\launcher_test.exe "$t\jar"
    if ($LASTEXITCODE) { throw 'launcher tests failed' }
    exit 0
}

New-Item -ItemType Directory -Force build, dist, build\nomanifest | Out-Null

# WinLibs links a default application manifest (default-manifest.o) into every exe, which clashes with ours
# ("ld: .rsrc merge failure: multiple non-default manifests"). An empty object found first via -B replaces it.
Set-Content -Path build\empty.c -Value '' -Encoding ascii
& gcc.exe -c -o build\nomanifest\default-manifest.o build\empty.c
if ($LASTEXITCODE) { throw 'compiling the empty default-manifest.o failed' }

& windres.exe -O coff launcher.rc build\launcher.res.o
if ($LASTEXITCODE) { throw 'windres failed' }
& gcc.exe -std=c99 -O2 -Wall -Wextra -Werror -municode -mwindows -static -s -fno-ident @jni `
    '-Wl,--no-insert-timestamp' '-Wl,--dynamicbase' '-Wl,--nxcompat' -Bbuild/nomanifest/ `
    -o build\launcher.exe launcher.c puff\puff.c build\launcher.res.o -lshell32
if ($LASTEXITCODE) { throw 'gcc failed' }

$new = (Get-FileHash -Algorithm SHA256 build\launcher.exe).Hash.ToLower()
if ($Check) {
    $old = (Get-FileHash -Algorithm SHA256 $out).Hash.ToLower()
    if ($new -eq $old) { "OK: rebuilt launcher matches $out ($new)" }
    else { Write-Error "rebuilt launcher differs from the committed $out`n  build: $new`n  dist:  $old"; exit 1 }
} else {
    Copy-Item -Force build\launcher.exe $out
    "$new  $out"
}
