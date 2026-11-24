# Build script for ShareSpace
Write-Host "========================================================"
Write-Host " Compiling ShareSpace Application and Tests..."
Write-Host "========================================================"

if (!(Test-Path "bin")) {
    New-Item -ItemType Directory -Path "bin" | Out-Null
}

$sources = Get-ChildItem -Path "src" -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName
javac -encoding UTF-8 -cp "lib/*;bin" -d bin $sources

if ($LASTEXITCODE -eq 0) {
    Write-Host "[SUCCESS] Compilation successful! Class files located in 'bin/'."
} else {
    Write-Host "[ERROR] Compilation failed with exit code $LASTEXITCODE."
}
