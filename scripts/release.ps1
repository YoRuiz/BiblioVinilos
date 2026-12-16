# T-03 / T-80: genera el APK de release firmado de BiblioVinilos.
# Guardado en UTF-8 con BOM para que Windows PowerShell 5.1 lea bien los acentos.
# La contraseña de la clave se teclea cada vez y no se guarda en ningún archivo: solo vive en una
# variable de entorno de este proceso mientras compila Gradle, y se borra al terminar.
param(
    [string]$Keystore = "C:\Users\Ruiz\Claves\BiblioVinilos\bibliovinilos.jks"
)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot

if (-not (Test-Path $Keystore)) { throw "No encuentro la clave de firma: $Keystore" }
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr" }

$apk = Join-Path $root "app\build\outputs\apk\release\app-release.apk"
if (Test-Path $apk) { Remove-Item $apk }

$secure = Read-Host "Contraseña de la clave de firma" -AsSecureString
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $env:BIBLIOVINILOS_KEYSTORE = $Keystore
    $env:BIBLIOVINILOS_KEYSTORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    # Sin demonio de Gradle: nada se queda en memoria con la contraseña después de compilar.
    # Sin cachés de configuración ni de compilación: podrían guardar la configuración de firma en disco.
    & (Join-Path $root "gradlew.bat") -p $root --no-daemon --no-configuration-cache --no-build-cache --console=plain `
        "-Pkotlin.compiler.execution.strategy=in-process" `
        :app:verifyReleaseWithoutToken :app:assembleRelease
    if ($LASTEXITCODE -ne 0) { throw "La compilación ha fallado" }
}
finally {
    Remove-Item Env:BIBLIOVINILOS_KEYSTORE_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:BIBLIOVINILOS_KEYSTORE -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
}

if (-not (Test-Path $apk)) { throw "No se ha generado el APK firmado ($apk)" }

# Comprueba la firma y muestra la huella del certificado: debe ser siempre la misma (RNF-11).
$sdk = Join-Path $env:LOCALAPPDATA "Android\Sdk"
$apksigner = Get-ChildItem (Join-Path $sdk "build-tools") -Directory |
    Sort-Object { [version]($_.Name -replace '[^0-9.].*$', '') } |
    Select-Object -Last 1 |
    ForEach-Object { Join-Path $_.FullName "apksigner.bat" }
& $apksigner verify --print-certs $apk | Select-String "SHA-256"
if ($LASTEXITCODE -ne 0) { throw "El APK no pasa la verificación de firma" }

# Versión del APK generado, para no confundirlo con uno anterior.
$aapt2 = Join-Path (Split-Path $apksigner) "aapt2.exe"
$badging = & $aapt2 dump badging $apk | Select-Object -First 1
$version = [regex]::Match($badging, "versionCode='(\d+)' versionName='([^']*)'")

Write-Host ""
Write-Host "APK firmado: $apk"
Write-Host "Versión: $($version.Groups[2].Value) (versionCode $($version.Groups[1].Value))"
