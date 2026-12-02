# FarmHisab verification script: unit tests, Android lint, and release APK build
$ErrorActionPreference = "Stop"

Write-Host "Running unit tests and Android lint..."
.\gradlew.bat testDebugUnitTest lintDebug

Write-Host "Building release APK..."
.\gradlew.bat assembleRelease

Write-Host "Verification complete."
