@echo off
echo ========================================
echo Compiling ShareSpace...
echo ========================================

if not exist bin mkdir bin

if exist sources.txt del sources.txt

for /r src %%f in (*.java) do echo %%f >> sources.txt

javac -encoding UTF-8 -cp "lib/*;bin" -d bin @sources.txt

if %ERRORLEVEL% EQU 0 (
    echo.
    echo Compilation successful!
) else (
    echo.
    echo Compilation failed!
)

del sources.txt
pause