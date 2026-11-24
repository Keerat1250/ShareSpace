# Run script for ShareSpace
if (!(Test-Path "bin/main/Main.class")) {
    Write-Host "Binaries not found. Building first..."
    .\build.ps1
}

java -Dfile.encoding=UTF-8 -cp "bin;lib/*" main.Main
