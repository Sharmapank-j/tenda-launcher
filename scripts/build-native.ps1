$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$root = (Get-Location).Path
function Check { if ($LASTEXITCODE -ne 0) { throw "Command failed ($LASTEXITCODE)" } }
$sdk = $env:ANDROID_HOME
if (-not $sdk) { $sdk = $env:ANDROID_SDK_ROOT }
if (-not $sdk) { $sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$env:ANDROID_HOME = $sdk
$env:ANDROID_NDK_HOME = Join-Path $sdk 'ndk/28.2.13676358'
$env:ANDROID_NDK_ROOT = $env:ANDROID_NDK_HOME
$env:ANDROID_NDK = $env:ANDROID_NDK_HOME
Remove-Item Env:ANDROID_NDK_LATEST_HOME -ErrorAction SilentlyContinue
if (-not (Test-Path $env:ANDROID_NDK_HOME)) { throw 'Install NDK 28.2.13676358 via Android Studio SDK Manager.' }
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android; Check
if (-not (Get-Command cargo-ndk -ErrorAction SilentlyContinue)) { cargo install cargo-ndk --version 4.1.2 --locked; Check }
Push-Location (Join-Path $root 'rust')
try { cargo ndk -t arm64-v8a -t armeabi-v7a -t x86_64 --platform 29 -o (Join-Path $root 'android/app/build/generated/tendaJni') build --release --locked -p tenda-android; Check } finally { Pop-Location }
