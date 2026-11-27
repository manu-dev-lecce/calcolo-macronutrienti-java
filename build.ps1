# Script di compilazione, test e packaging standalone per Gym AC (con FlatLaf 3.2.5)
$ErrorActionPreference = "Stop"

$flatLafVersion = "3.2.5"
$flatLafJar = "lib\flatlaf-$flatLafVersion.jar"
$flatLafUrl = "https://repo1.maven.org/maven2/com/formdev/flatlaf/$flatLafVersion/flatlaf-$flatLafVersion.jar"

Write-Host "==> Verifica dipendenza FlatLaf ($flatLafVersion)..." -ForegroundColor Cyan
New-Item -ItemType Directory -Force -Path "lib" | Out-Null
if (-not (Test-Path $flatLafJar)) {
    Write-Host "==> Download di FlatLaf $flatLafVersion da Maven Central..." -ForegroundColor Yellow
    Invoke-WebRequest -Uri $flatLafUrl -OutFile $flatLafJar
}

Write-Host "==> Pulizia e preparazione target..." -ForegroundColor Cyan
if (Test-Path "target\classes") { Remove-Item -Recurse -Force "target\classes" -ErrorAction SilentlyContinue }
if (Test-Path "target\test-classes") { Remove-Item -Recurse -Force "target\test-classes" -ErrorAction SilentlyContinue }
if (Test-Path "target\jar-staging") { Remove-Item -Recurse -Force "target\jar-staging" -ErrorAction SilentlyContinue }
New-Item -ItemType Directory -Force -Path "target\classes" | Out-Null
New-Item -ItemType Directory -Force -Path "target\test-classes" | Out-Null

Write-Host "==> Compilazione sorgenti Java 17..." -ForegroundColor Cyan
$sources = Get-ChildItem -Recurse -Filter "*.java" src\main\java | ForEach-Object { $_.FullName }
& javac -encoding UTF-8 -cp "lib\*" -d target\classes $sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "==> Copia risorse (dati JSON e icone)..." -ForegroundColor Cyan
if (Test-Path "src\main\resources") {
    Copy-Item -Recurse -Force src\main\resources\* target\classes\
}

Write-Host "==> Esecuzione Test Suite..." -ForegroundColor Cyan
& javac -encoding UTF-8 -cp "target\classes;lib\*" -d target\test-classes src\test\java\it\gymac\TestRunner.java
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& java "-Dfile.encoding=UTF-8" -cp "target\classes;target\test-classes;lib\*" it.gymac.TestRunner
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "==> Creazione JAR eseguibile standalone (con FlatLaf integrato)..." -ForegroundColor Cyan
Stop-Process -Name javaw -Force -ErrorAction SilentlyContinue
Start-Sleep -Milliseconds 500

$stagingDir = "target\jar-staging"
New-Item -ItemType Directory -Force -Path $stagingDir | Out-Null

Push-Location $stagingDir
try {
    & jar xf "..\..\$flatLafJar"
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
} finally {
    Pop-Location
}

# Rimuove i metadati di firma/modulo di FlatLaf prima di unire le classi applicative
Remove-Item -Force -ErrorAction SilentlyContinue "$stagingDir\module-info.class"
Remove-Item -Force -ErrorAction SilentlyContinue "$stagingDir\META-INF\MANIFEST.MF"
Remove-Item -Force -ErrorAction SilentlyContinue "$stagingDir\META-INF\*.SF", "$stagingDir\META-INF\*.DSA", "$stagingDir\META-INF\*.RSA"

Copy-Item -Recurse -Force target\classes\* $stagingDir\

$manifestPath = "target\MANIFEST.MF"
@"
Manifest-Version: 1.0
Main-Class: it.gymac.app.Main
Multi-Release: true

"@ | Set-Content -Encoding ASCII -Path $manifestPath

& jar cfm target\calcolo-macronutrienti-java-1.0.0.jar $manifestPath -C $stagingDir .
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Remove-Item -Recurse -Force $stagingDir -ErrorAction SilentlyContinue
Remove-Item -Force $manifestPath -ErrorAction SilentlyContinue

Write-Host "==> Build completata con successo! JAR generato in target\calcolo-macronutrienti-java-1.0.0.jar" -ForegroundColor Green
