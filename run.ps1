# run.ps1 —— 一键编译 Debug APK、安装到设备并启动
# 用法：双击 run.bat，或在本目录执行 powershell -ExecutionPolicy Bypass -File .\run.ps1

$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$appId     = 'com.example.android_pomodoro'
$activity  = "$appId/.MainActivity"
$apk       = Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk'

function Write-Step($msg) { Write-Host "`n=== $msg ===" -ForegroundColor Cyan }
function Write-Ok($msg)   { Write-Host "[OK] $msg" -ForegroundColor Green }
function Write-Warn($msg) { Write-Host "[!]  $msg" -ForegroundColor Yellow }

# ---------------------------------------------------------------
# 1. 修正 GRADLE_USER_HOME
#    如果 ~\.gradle 是指向别处的 junction（常见于把 C 盘缓存放 D 盘），
#    Gradle 在软链接下创建临时目录会失败，这里提前解析真实路径。
# ---------------------------------------------------------------
$gradleHome = Join-Path $env:USERPROFILE '.gradle'
if (Test-Path $gradleHome) {
    $item = Get-Item $gradleHome -Force
    if ($item.Target) {
        $env:GRADLE_USER_HOME = [string]$item.Target
        Write-Host "检测到 .gradle 为软链接，GRADLE_USER_HOME=$env:GRADLE_USER_HOME"
    }
}

# ---------------------------------------------------------------
# 2. 编译
# ---------------------------------------------------------------
Write-Step '编译 Debug APK'
& (Join-Path $PSScriptRoot 'gradlew.bat') assembleDebug --console=plain
if ($LASTEXITCODE -ne 0) {
    Write-Host "`n编译失败，请查看上方报错。" -ForegroundColor Red
    exit 1
}
Write-Ok "编译完成：$apk"

# ---------------------------------------------------------------
# 3. 定位 adb（优先读 local.properties 的 sdk.dir）
# ---------------------------------------------------------------
Write-Step '查找 adb'
$adb = $null
$localProps = Join-Path $PSScriptRoot 'local.properties'
if (Test-Path $localProps) {
    $line = Select-String -Path $localProps -Pattern '^sdk\.dir=' | Select-Object -First 1
    if ($line) {
        $sdk = ($line.Line -replace '^sdk\.dir=', '').Replace('\\', '\').Replace('\:', ':')
        $candidate = Join-Path $sdk 'platform-tools\adb.exe'
        if (Test-Path $candidate) { $adb = $candidate }
    }
}
if (-not $adb) {
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { $adb = $cmd.Source }
}
if (-not $adb) {
    Write-Warn '没找到 adb，跳过安装步骤。编译已成功，APK 在：'
    Write-Host $apk -ForegroundColor Green
    Write-Host '把上面这个 app-debug.apk 拖进模拟器，或用其他设备手动安装即可。'
    exit 0
}
Write-Ok "adb: $adb"

# ---------------------------------------------------------------
# 4. 检查设备
# ---------------------------------------------------------------
Write-Step '检查已连接设备'
$devices = & $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\sdevice$' }
if (-not $devices) {
    Write-Warn '没有检测到设备或模拟器，跳过安装步骤。'
    Write-Host ''
    Write-Host '编译是成功的，安装包已经生成好了：' -ForegroundColor Green
    Write-Host "  $apk" -ForegroundColor Green
    Write-Host ''
    Write-Host '想让它自动装到设备上，先做其中一件再重新双击 run.bat：'
    Write-Host '  1) 启动 Android 模拟器（Android Studio 的 Device Manager 里点绿色三角）'
    Write-Host '  2) 手机连 USB，打开开发者选项 → USB 调试，弹窗点允许'
    exit 0
}
$deviceId = ($devices | Select-Object -First 1) -replace '\s+device$', ''
Write-Ok "目标设备：$deviceId"

# ---------------------------------------------------------------
# 5. 安装并启动
# ---------------------------------------------------------------
Write-Step '安装 APK'
& $adb -s $deviceId install -r $apk
if ($LASTEXITCODE -ne 0) {
    Write-Host '安装失败，请检查设备是否已授权本机调试。' -ForegroundColor Red
    exit 1
}

Write-Step '启动 App'
& $adb -s $deviceId shell am start -n $activity
Write-Ok '完成，看手机屏幕。'