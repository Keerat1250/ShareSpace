@echo off
echo ========================================================
echo  Compiling ShareSpace Application and Tests...
echo ========================================================
if not exist "bin" mkdir bin
javac -encoding UTF-8 -cp "lib/*;bin" -d bin src\main\java\*.java src\main\java\model\*.java src\main\java\interfaces\*.java src\main\java\exceptions\*.java src\main\java\collections\*.java src\main\java\database\*.java src\main\java\dao\*.java src\main\java\service\*.java src\main\java\ui\*.java src\main\java\util\*.java src\main\java\concurrency\*.java src\test\java\*.java
if %ERRORLEVEL% equ 0 (
    echo [SUCCESS] Compilation finished successfully. Output in bin/
) else (
    echo [ERROR] Compilation failed with error code %ERRORLEVEL%.
)
