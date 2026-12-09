<#
.SYNOPSIS
    Tu dong tai bo cong cu toi thieu (JDK 17 neu chua co, Gradle 8.7, Android SDK 34)
    va bien dich du an LichVietAndroid thanh file .APK bang Windows PowerShell 5.1+.

.USAGE
    powershell -ExecutionPolicy Bypass -File .\build_apk.ps1
#>

param(
    [ValidateSet("Debug", "Release")]
    [string]$BuildType = "Debug"
)

$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$ProjectDir = $PSScriptRoot
if (-not (Test-Path (Join-Path $ProjectDir "settings.gradle.kts"))) {
    Write-Host "[LOI] Hay dat file build_apk.ps1 vao ben trong thu muc LichVietAndroid (cung cap voi settings.gradle.kts)." -ForegroundColor Red
    exit 1
}

# Luu cong cu vao thu muc khong dau (tranh loi duong dan tieng Viet voi Android SDK/aapt2)
$ToolsDir  = Join-Path $env:LOCALAPPDATA "LichVietBuildTools"
$JdkDir    = Join-Path $ToolsDir "jdk17"
$GradleDir = Join-Path $ToolsDir "gradle-8.7"
$SdkDir    = Join-Path $ToolsDir "android-sdk"
New-Item -ItemType Directory -Force -Path $ToolsDir | Out-Null

function Download-File {
    param([string]$Url, [string]$OutFile)
    Write-Host "-> Dang tai: $Url" -ForegroundColor Cyan
    $ProgressPreference = 'SilentlyContinue'
    Invoke-WebRequest -Uri $Url -OutFile $OutFile -UseBasicParsing
}

function Invoke-Native {
    param([scriptblock]$Command)
    $prevPref = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        & $Command
    } finally {
        $ErrorActionPreference = $prevPref
    }
}

# ==============================================================================
# 1. KIEM TRA / TAI JDK 17+ (HO TRO SAN JDK 17 HOAC JDK 21)
# ==============================================================================
$JavaHome = $env:JAVA_HOME
$UseLocalJdk = $true
if ($JavaHome -and (Test-Path (Join-Path $JavaHome "bin\javac.exe"))) {
    $javaExe = Join-Path $JavaHome "bin\java.exe"
    $verOut = Invoke-Native { & $javaExe -version 2>&1 | Out-String }
    if ($verOut -match 'version "17\.' -or $verOut -match 'version "21\.') {
        Write-Host "[OK] Su dung JDK san co: $JavaHome" -ForegroundColor Green
        $UseLocalJdk = $false
    }
}

if ($UseLocalJdk) {
    $ExistingJdk = Get-ChildItem -Path $JdkDir -Directory -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $ExistingJdk) {
        Write-Host "[1/4] Dang tai JDK 17 portable..." -ForegroundColor Yellow
        $JdkZip = Join-Path $ToolsDir "jdk17.zip"
        $JdkUrl = "https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse"
        Download-File -Url $JdkUrl -OutFile $JdkZip
        New-Item -ItemType Directory -Force -Path $JdkDir | Out-Null
        Expand-Archive -Path $JdkZip -DestinationPath $JdkDir -Force
        Remove-Item $JdkZip -Force
        $ExistingJdk = Get-ChildItem -Path $JdkDir -Directory | Select-Object -First 1
    }
    $JavaHome = $ExistingJdk.FullName
    Write-Host "[OK] JDK 17 san sang tai: $JavaHome" -ForegroundColor Green
}
$env:JAVA_HOME = $JavaHome
$env:PATH = "$(Join-Path $JavaHome 'bin');$env:PATH"

# ==============================================================================
# 2. KIEM TRA / TAI GRADLE 8.7
# ==============================================================================
$GradleExe = Join-Path $GradleDir "bin\gradle.bat"
if (-not (Test-Path $GradleExe)) {
    Write-Host "[2/4] Dang tai Gradle 8.7..." -ForegroundColor Yellow
    $GradleZip = Join-Path $ToolsDir "gradle-8.7-bin.zip"
    Download-File -Url "https://services.gradle.org/distributions/gradle-8.7-bin.zip" -OutFile $GradleZip
    Expand-Archive -Path $GradleZip -DestinationPath $ToolsDir -Force
    Remove-Item $GradleZip -Force
}
Write-Host "[OK] Gradle 8.7 san sang: $GradleExe" -ForegroundColor Green

# ==============================================================================
# 3. KIEM TRA / TAI ANDROID COMMAND-LINE TOOLS & SDK 34
# ==============================================================================
$AndroidSdk = if ($env:ANDROID_HOME -and (Test-Path $env:ANDROID_HOME)) { $env:ANDROID_HOME } else { $SdkDir }
$CmdlineLatest = Join-Path $AndroidSdk "cmdline-tools\latest"
$SdkManager = Join-Path $CmdlineLatest "bin\sdkmanager.bat"

if (-not (Test-Path $SdkManager)) {
    Write-Host "[3/4] Dang tai Android Command-line Tools..." -ForegroundColor Yellow
    $CmdZip = Join-Path $ToolsDir "cmdline-tools.zip"
    Download-File -Url "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip" -OutFile $CmdZip

    $TempExtract = Join-Path $ToolsDir "cmdline-extract"
    if (Test-Path $TempExtract) { Remove-Item $TempExtract -Recurse -Force }
    Expand-Archive -Path $CmdZip -DestinationPath $TempExtract -Force
    Remove-Item $CmdZip -Force

    New-Item -ItemType Directory -Force -Path (Join-Path $AndroidSdk "cmdline-tools") | Out-Null
    if (Test-Path $CmdlineLatest) { Remove-Item $CmdlineLatest -Recurse -Force }
    Move-Item -Path (Join-Path $TempExtract "cmdline-tools") -Destination $CmdlineLatest
    Remove-Item $TempExtract -Recurse -Force
}

$env:ANDROID_HOME = $AndroidSdk
$env:ANDROID_SDK_ROOT = $AndroidSdk

$Platform34 = Join-Path $AndroidSdk "platforms\android-34"
$BuildTools34 = Join-Path $AndroidSdk "build-tools\34.0.0"
if (-not (Test-Path $Platform34) -or -not (Test-Path $BuildTools34)) {
    Write-Host "[3/4] Dang chap nhan ban quyen va cai Android SDK 34 + Build Tools 34.0.0..." -ForegroundColor Yellow
    $YesInput = ("y`n" * 20)
    Invoke-Native { $YesInput | & $SdkManager --sdk_root="$AndroidSdk" --licenses | Out-Null }
    Invoke-Native { & $SdkManager --sdk_root="$AndroidSdk" "platform-tools" "platforms;android-34" "build-tools;34.0.0" }
}
Write-Host "[OK] Android SDK 34 san sang tai: $AndroidSdk" -ForegroundColor Green

# Ghi file local.properties cho Gradle
$EscapedSdk = $AndroidSdk.Replace("\", "\\").Replace(":", "\:")
Set-Content -Path (Join-Path $ProjectDir "local.properties") -Value "sdk.dir=$EscapedSdk" -Encoding ASCII

# ==============================================================================
# 4. BIEN DICH APK
# ==============================================================================
Write-Host "[4/4] Dang bien dich file APK ($BuildType)..." -ForegroundColor Yellow
Push-Location $ProjectDir
try {
    $Task = if ($BuildType -eq "Release") { "assembleRelease" } else { "assembleDebug" }
    Invoke-Native { & $GradleExe $Task --no-daemon }
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle bien dich that bai (ma loi: $LASTEXITCODE)."
    }
} finally {
    Pop-Location
}

$ApkSubPath = if ($BuildType -eq "Release") {
    "app\build\outputs\apk\release\app-release-unsigned.apk"
} else {
    "app\build\outputs\apk\debug\app-debug.apk"
}
$BuiltApk = Join-Path $ProjectDir $ApkSubPath
$FinalApk = Join-Path $ProjectDir "LichVietCaNhan-$($BuildType.ToLower()).apk"

if (Test-Path $BuiltApk) {
    Copy-Item -Path $BuiltApk -Destination $FinalApk -Force
    Write-Host ""
    Write-Host "============================================================" -ForegroundColor Green
    Write-Host " BIEN DICH THANH CONG!" -ForegroundColor Green
    Write-Host " File APK: $FinalApk" -ForegroundColor White
    Write-Host "============================================================" -ForegroundColor Green
} else {
    Write-Host "[LOI] Khong tim thay file APK tai $BuiltApk" -ForegroundColor Red
    exit 1
}
