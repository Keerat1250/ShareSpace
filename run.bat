@echo off
if not exist "bin\Main.class" (
    echo Building project first...
    call build.bat
)
java -Dfile.encoding=UTF-8 -cp "bin;lib/*" Main
