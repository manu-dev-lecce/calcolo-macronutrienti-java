# Script di compilazione e packaging nativo Windows (.exe portabile con runtime Java 17 incluso)
$ErrorActionPreference = "Stop"

$appName = "Gym AC"
$appVersion = "1.0.0"
$jarName = "calcolo-macronutrienti-java-$appVersion.jar"
$jarPath = "target\$jarName"
$inputDir = "target\jpackage-input"
$outputDir = "target\windows-app"
$appImageDir = "$outputDir\$appName"

Push-Location $PSScriptRoot
try {
    Write-Host "==> Fase 1: Compilazione, Test Suite e Build JAR..." -ForegroundColor Cyan
    & "$PSScriptRoot\build.ps1"
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    if (-not (Test-Path $jarPath)) {
        throw "JAR standalone non trovato: $jarPath"
    }

    $jpackageCmd = Get-Command jpackage -ErrorAction SilentlyContinue
    if (-not $jpackageCmd -and $env:JAVA_HOME) {
        $candidate = Join-Path $env:JAVA_HOME "bin\jpackage.exe"
        if (Test-Path $candidate) {
            $jpackageCmd = $candidate
        }
    }
    if (-not $jpackageCmd) {
        throw "jpackage non trovato. Assicurati di avere JDK 17+ configurato nel PATH o in JAVA_HOME."
    }
    $jpackageExe = if ($jpackageCmd -is [System.Management.Automation.CommandInfo]) { $jpackageCmd.Source } else { $jpackageCmd }

    Write-Host "==> Fase 2: Chiusura eventuali istanze attive di '$appName'..." -ForegroundColor Cyan
    Stop-Process -Name $appName -Force -ErrorAction SilentlyContinue
    Start-Sleep -Milliseconds 400

    Write-Host "==> Fase 3: Preparazione staging per jpackage..." -ForegroundColor Cyan
    if (Test-Path $inputDir) { Remove-Item -Recurse -Force $inputDir }
    if (Test-Path $appImageDir) { Remove-Item -Recurse -Force $appImageDir }
    New-Item -ItemType Directory -Force -Path $inputDir | Out-Null
    New-Item -ItemType Directory -Force -Path $outputDir | Out-Null
    Copy-Item -Force $jarPath "$inputDir\$jarName"

    Write-Host "==> Fase 4: Generazione applicazione portabile Windows (.exe + JRE)..." -ForegroundColor Cyan
    $jpackageArgs = @(
        "--type", "app-image",
        "--name", $appName,
        "--app-version", $appVersion,
        "--vendor", "Gym AC",
        "--description", "Calcolo Macronutrienti, Fabbisogno Calorico e Diario Alimentare",
        "--input", $inputDir,
        "--main-jar", $jarName,
        "--main-class", "it.gymac.app.Main",
        "--dest", $outputDir,
        "--add-modules", "java.base,java.desktop,jdk.localedata",
        "--jlink-options", "--strip-native-commands --strip-debug --no-man-pages --no-header-files --compress=2 --include-locales=it,en",
        "--java-options", "-Dfile.encoding=UTF-8",
        "--java-options", "-Dsun.java2d.uiScale.enabled=true"
    )

    $customIcon = "src\main\resources\icons\app.ico"
    if (Test-Path $customIcon) {
        $jpackageArgs += @("--icon", $customIcon)
    }

    & $jpackageExe @jpackageArgs
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    Remove-Item -Recurse -Force $inputDir -ErrorAction SilentlyContinue

    $exePath = Join-Path $appImageDir "$appName.exe"
    if (-not (Test-Path $exePath)) {
        throw "Eseguibile Windows non generato: $exePath"
    }

    Write-Host "==> Compilazione Windows completata con successo!" -ForegroundColor Green
    Write-Host "    - JAR standalone : $jarPath" -ForegroundColor Gray
    Write-Host "    - App portabile  : $exePath" -ForegroundColor Gray
} finally {
    Pop-Location
}
