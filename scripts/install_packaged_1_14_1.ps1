param(
    [string]$Apk = (Join-Path $PSScriptRoot 'Michi-Musica-1.14.1-para-actualizar.apk'),
    [string]$KeyStore = (Join-Path $env:USERPROFILE '.android/debug.keystore'),
    [string]$SdkRoot = $env:ANDROID_SDK_ROOT,
    [switch]$SoloPreparar
)
$ErrorActionPreference = 'Stop'
$expectedApk = 'ab935536f64e77fad867b02fa2bdd995f4accc224a441a4aeeb0d1c9c2d333ba'
$expectedSigner = '0b86c34ddf201fb57a3d1622b7f6ff6d160ee450d91f620a7e6e63bf1130d300'
$package = 'com.ainalluna.michimusica'

if (-not (Test-Path -LiteralPath $Apk -PathType Leaf)) { throw 'No se encuentra la APK del paquete.' }
if ((Get-FileHash -LiteralPath $Apk -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expectedApk) {
    throw 'La APK no coincide con la version 1.14.1 validada. Se detiene la instalacion.'
}
if (-not (Test-Path -LiteralPath $KeyStore -PathType Leaf)) {
    throw 'Ejecuta este paquete en el ordenador anterior, donde existe .android/debug.keystore.'
}

# Use installed tools and the original key in place; never copy or regenerate it.
if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin/java.exe'))) {
    $javaCandidates = @(
        (Join-Path $env:USERPROFILE '.jdks/jbr-21.0.11'),
        (Join-Path $env:ProgramFiles 'Android/Android Studio/jbr')
    )
    $javaCommand = Get-Command java -ErrorAction SilentlyContinue
    if ($javaCommand) { $javaCandidates += Split-Path (Split-Path $javaCommand.Source -Parent) -Parent }
    $javaHomeFound = $javaCandidates | Where-Object { Test-Path (Join-Path $_ 'bin/keytool.exe') } | Select-Object -First 1
    if (-not $javaHomeFound) { throw 'Selecciona el JDK del ordenador anterior mediante JAVA_HOME.' }
    $env:JAVA_HOME = $javaHomeFound
}
$keytool = Join-Path $env:JAVA_HOME 'bin/keytool.exe'
if (-not $SdkRoot) { $SdkRoot = $env:ANDROID_HOME }
if (-not $SdkRoot) { $SdkRoot = Join-Path $env:LOCALAPPDATA 'Android/Sdk' }
$buildTools = Join-Path $SdkRoot 'build-tools'
$signer = Get-ChildItem -Path (Join-Path $buildTools '*/apksigner.bat') -ErrorAction SilentlyContinue |
    Sort-Object { try { [version]$_.Directory.Name } catch { [version]'0.0' } } -Descending |
    Select-Object -First 1 -ExpandProperty FullName
if (-not $signer) { throw 'No se encuentra apksigner. Indica el SDK existente con -SdkRoot.' }

$resultFolder = Join-Path (Split-Path (Resolve-Path -LiteralPath $Apk).Path -Parent) 'resultado'
New-Item -ItemType Directory -Force -Path $resultFolder | Out-Null
$certificate = Join-Path $resultFolder 'certificado-publico.der'
# Android's standard debug key uses this public default password, not a release secret.
& $keytool -exportcert -keystore $KeyStore -storepass android -alias androiddebugkey -file $certificate
if ($LASTEXITCODE -ne 0) { throw 'No se pudo leer el certificado de la clave debug original.' }
if ((Get-FileHash -LiteralPath $certificate -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expectedSigner) {
    throw 'Esta clave no corresponde a la app del Pixel. No se ha instalado ni borrado nada. Usa el ordenador anterior.'
}

function Assert-OriginalSignature([string]$Path) {
    $verification = (& $signer verify --print-certs $Path) -join "`n"
    if ($LASTEXITCODE -ne 0 -or $verification -notmatch "certificate SHA-256 digest: $expectedSigner") {
        throw 'La firma no coincide con la app personal. Se detiene la actualizacion.'
    }
}

$signedApk = Join-Path $resultFolder 'Michi-Musica-1.14.1-actualizacion.apk'
& $signer sign --ks $KeyStore --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out $signedApk $Apk
if ($LASTEXITCODE -ne 0) { throw 'No se pudo firmar la actualizacion.' }
Assert-OriginalSignature $signedApk
Write-Output "APK firmada con la clave original: $signedApk"
if ($SoloPreparar) { return }

$adbPath = Join-Path $SdkRoot 'platform-tools/adb.exe'
if (-not (Test-Path -LiteralPath $adbPath)) {
    $adbCommand = Get-Command adb -ErrorAction SilentlyContinue
    if (-not $adbCommand) { throw 'No se encuentra ADB en el SDK ni en PATH.' }
    $adbPath = $adbCommand.Source
}
$state = (& $adbPath get-state) -join ''
if ($LASTEXITCODE -ne 0 -or $state.Trim() -ne 'device') {
    throw 'Conecta el Pixel con el ADB ya configurado en este ordenador. Consulta docs/INSTALACION_ADB.md; no regeneres claves.'
}
$installedPath = (& $adbPath shell pm path $package) -join ''
if ($LASTEXITCODE -ne 0 -or -not $installedPath.StartsWith('package:')) {
    throw 'No se ha encontrado la app personal instalada. Comprueba que es el Pixel correcto.'
}
$installedApk = Join-Path $resultFolder 'version-anterior.apk'
& $adbPath pull $installedPath.Trim().Substring(8) $installedApk
if ($LASTEXITCODE -ne 0) { throw 'No se pudo comprobar la app instalada.' }
Assert-OriginalSignature $installedApk

# Android checks the signature again. Never uninstall, clear data, or allow a downgrade.
& $adbPath install -r $signedApk
if ($LASTEXITCODE -ne 0) { throw 'Android no ha completado la actualizacion. Conserva la app y sus datos; revisa el error anterior.' }
$packageInfo = (& $adbPath shell dumpsys package $package) -join "`n"
if ($LASTEXITCODE -ne 0 -or $packageInfo -notmatch 'versionName=1\.14\.1\b' -or $packageInfo -notmatch 'versionCode=25\b') {
    throw 'La instalacion respondio, pero no se ha confirmado la version 1.14.1 (25).'
}
& $adbPath shell am start -n "$package/.MainActivity"
Write-Output 'Michi 1.14.1 instalada mediante actualizacion. Los datos de la app se conservan.'
