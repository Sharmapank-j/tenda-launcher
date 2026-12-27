param([switch]$SkipNative)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$root = (Get-Location).Path
if (-not $env:ANDROID_HOME) { if ($env:ANDROID_SDK_ROOT) { $env:ANDROID_HOME=$env:ANDROID_SDK_ROOT } else { $env:ANDROID_HOME=Join-Path $env:LOCALAPPDATA 'Android\Sdk' } }
if (-not $env:JAVA_HOME) { $jbr=Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'; if (Test-Path $jbr) { $env:JAVA_HOME=$jbr } }
if (-not $SkipNative) { & "$PSScriptRoot/build-native.ps1" }
$gradlew = Join-Path $root 'gradlew.bat'
if (Test-Path $gradlew) {
    $gradle = $gradlew
} else {
    $dist='8.13'; $cache=Join-Path $root '.tools'; $gradle=Join-Path $cache "gradle-$dist/bin/gradle.bat"
    if (-not (Test-Path $gradle)) {
        New-Item -ItemType Directory -Force $cache | Out-Null
        $url="https://services.gradle.org/distributions/gradle-$dist-bin.zip"; $zip=Join-Path $cache "gradle-$dist-bin.zip"
        Invoke-WebRequest $url -OutFile $zip
        $shaFile="$zip.sha256"; Invoke-WebRequest "$url.sha256" -OutFile $shaFile
        $expected=(Get-Content $shaFile -Raw).Trim().Split(' ')[0].ToLowerInvariant()
        if ((Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) { throw 'Gradle SHA256 mismatch' }
        Expand-Archive $zip -DestinationPath $cache -Force
    }
}
& $gradle testDebugUnitTest lintDebug assembleDebug
if ($LASTEXITCODE -ne 0) { throw 'Android build failed' }
Write-Host 'Debug APK: android/app/build/outputs/apk/debug/app-debug.apk'
