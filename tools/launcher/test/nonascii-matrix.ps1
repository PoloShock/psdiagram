<#
Runs one case of the manual launcher matrix ("After building a new exe" in docs/dev/launcher.md): starts PS Diagram.exe from
-AppDir with TEMP/TMP = -TempDir and an optional file argument, waits, screenshots the screen and stops the started
processes. Results go to <WorkDir>\results\<Name> (summary.txt, screen.png, psdiagram.log).

The app gets a fresh user.home under <WorkDir>\home\<Name> (the real ~/.psdiagram stays untouched), and its DNS points
to 127.0.0.1, so test starts never reach psdiagram.cz.

Example cases on code page 1252 ("č" is outside it), with $c = [char]0x010D:
  control: ASCII app folder, ASCII TEMP
  A:       app folder with "Bar${c}a"           -> message "Chyba: nevhodné umístění", launcher exit code 3
  B:       ASCII app folder, TEMP with "Bar${c}a" -> starts, JNA DLL in %ProgramData%\PS Diagram\jna
  C:       ASCII app folder, file argument "sou${c}et.psdiagram" in a "Bar${c}a" folder -> the file opens
Delete %ProgramData%\PS Diagram afterwards.
#>
param(
    [Parameter(Mandatory)] [string] $WorkDir,  # an ASCII folder for results and test homes
    [Parameter(Mandatory)] [string] $Name,     # case id, e.g. A
    [Parameter(Mandatory)] [string] $AppDir,   # folder with PS Diagram.exe, psdiagram.jar, lib\ and jre\
    [Parameter(Mandatory)] [string] $TempDir,  # TEMP/TMP for the case
    [string] $FileArg = '',
    [int] $Wait = 15
)
$ErrorActionPreference = 'Stop'
$out = Join-Path $WorkDir "results\$Name"
$home_ = Join-Path $WorkDir "home\$Name"
$hosts = Join-Path $WorkDir 'empty-hosts'
if (Test-Path $home_) { Remove-Item -Recurse -Force $home_ }
New-Item -ItemType Directory -Force $out, $TempDir, $home_ | Out-Null
if (-not (Test-Path $hosts)) { New-Item -ItemType File $hosts | Out-Null }

$psi = New-Object Diagnostics.ProcessStartInfo
$psi.FileName = Join-Path $AppDir 'PS Diagram.exe'
$psi.WorkingDirectory = $WorkDir
$psi.UseShellExecute = $false
if ($FileArg) { $psi.Arguments = '"' + $FileArg + '"' }
$psi.EnvironmentVariables['TEMP'] = $TempDir
$psi.EnvironmentVariables['TMP'] = $TempDir
$psi.EnvironmentVariables['JAVA_TOOL_OPTIONS'] = "-Duser.home=$home_ -Djdk.net.hosts.file=$hosts " +
    '-Dsun.net.spi.nameservice.provider.1=dns,sun -Dsun.net.spi.nameservice.nameservers=127.0.0.1'

$t0 = Get-Date
$launcher = [Diagnostics.Process]::Start($psi)
Start-Sleep -Seconds $Wait
$launcher.Refresh()
$launcherExit = if ($launcher.HasExited) { $launcher.ExitCode } else { 'running' }

$procs = Get-Process -Name javaw, java, 'PS Diagram' -ErrorAction SilentlyContinue |
    Where-Object { $_.StartTime -ge $t0.AddSeconds(-1) }
$wins = $procs | ForEach-Object { "$($_.ProcessName)[$($_.Id)] title='$($_.MainWindowTitle)'" }

Add-Type -AssemblyName System.Windows.Forms, System.Drawing
$b = [Windows.Forms.SystemInformation]::VirtualScreen
$bmp = New-Object Drawing.Bitmap $b.Width, $b.Height
$g = [Drawing.Graphics]::FromImage($bmp)
$g.CopyFromScreen($b.Left, $b.Top, 0, 0, $bmp.Size)
$bmp.Save((Join-Path $out 'screen.png'), [Drawing.Imaging.ImageFormat]::Png)
$g.Dispose(); $bmp.Dispose()

$log = Join-Path $home_ '.psdiagram\psdiagram.log'
if (Test-Path $log) { Copy-Item $log $out }
$jna = Get-ChildItem $TempDir -Recurse -Filter 'jna*' -ErrorAction SilentlyContinue | ForEach-Object FullName

$procs | ForEach-Object { Stop-Process -Id $_.Id -Force -ErrorAction SilentlyContinue }
if (-not $launcher.HasExited) { Stop-Process -Id $launcher.Id -Force -ErrorAction SilentlyContinue }

$summary = @(
    "run: $Name"
    "exe: $($psi.FileName)"
    "TEMP: $TempDir"
    "arg: $FileArg"
    "launcher exit: $launcherExit"
    "processes after ${Wait}s: $($wins -join '; ')"
    "jna in TEMP: $($jna -join '; ')"
)
$summary | Set-Content -Encoding UTF8 (Join-Path $out 'summary.txt')
$summary
