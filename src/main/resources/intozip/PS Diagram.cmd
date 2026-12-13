@echo off
rem Starts PS Diagram without "PS Diagram.exe", for when Windows or an antivirus blocks that file.
if not exist "%~dp0jre\bin\javaw.exe" goto system_java
start "PS Diagram" /d "%~dp0." "%~dp0jre\bin\javaw.exe" -jar psdiagram.jar
exit /b

:system_java
start "PS Diagram" /d "%~dp0." javaw.exe -jar psdiagram.jar
