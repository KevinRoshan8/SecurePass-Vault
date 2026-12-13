$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$jdk = Split-Path -Parent (Split-Path -Parent (Get-Command jpackage).Source)
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME/bin/jpackage.exe")) { $jdk = $env:JAVA_HOME }
$env:PATH = "$jdk/bin;$root/wix311;" + $env:PATH
$stage = Join-Path $root ('build/package-' + [guid]::NewGuid().ToString('N'))
$jarDir = Join-Path $stage input
& "$PSScriptRoot/build_jar.ps1" -OutputDirectory $jarDir
$modules = 'javafx.controls,javafx.fxml,java.net.http,java.prefs,java.logging,jdk.crypto.ec,jdk.crypto.mscapi,jdk.unsupported'
& jlink --module-path "$jdk/jmods;$root/javafx-sdk-21.0.2/lib" --add-modules $modules --output "$stage/runtime" --strip-debug --no-header-files --no-man-pages
if ($LASTEXITCODE) { throw 'Runtime build failed' }
Copy-Item "$root/javafx-sdk-21.0.2/bin/*.dll" -Destination "$stage/runtime/bin"
$appArgs = @('--name','SecurePassVault','--app-version','1.1.0','--vendor','SecurePass Technologies','--icon',"$root/assets/app_icon.ico")
& jpackage --type app-image @appArgs --input $jarDir --main-jar SecurePassVault.jar --main-class AppLauncher --runtime-image "$stage/runtime" --dest "$stage/image"
if ($LASTEXITCODE) { throw 'Application image build failed' }
& jpackage --type exe @appArgs --app-image "$stage/image/SecurePassVault" --win-menu --win-shortcut --win-per-user-install --win-dir-chooser --dest "$stage/installer"
if ($LASTEXITCODE) { throw 'Installer build failed' }
$dest = New-Item -Type Directory -Path "$root/dist" -Force
Copy-Item -LiteralPath "$stage/installer/SecurePassVault-1.1.0.exe" -Destination "$dest/SecurePassVault-1.1.0-Setup.exe" -Force
Write-Host "Verified output exists: $dest/SecurePassVault-1.1.0-Setup.exe"
Write-Host "Application image: $stage/image/SecurePassVault"
