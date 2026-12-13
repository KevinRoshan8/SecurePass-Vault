param([string]$OutputDirectory)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
if (-not $OutputDirectory) { $OutputDirectory = Join-Path $root 'build/jar' }
$build = Join-Path $root ('build/compile-' + [guid]::NewGuid().ToString('N'))
$classes = New-Item -Type Directory -Path "$build/classes" -Force
$fx = Join-Path $root 'javafx-sdk-21.0.2/lib'
$sources = (Get-ChildItem (Join-Path $root Codebase) -Recurse -Filter *.java).FullName
& javac --release 21 -encoding UTF-8 --module-path $fx --add-modules javafx.controls,javafx.fxml -d $classes.FullName $sources
if ($LASTEXITCODE) { throw 'Compilation failed' }
foreach ($resource in 'resources/common_passwords.txt','resources/english_words.txt','resources/vault.css','assets/logo.png') {
    $sourceRoot = if ($resource.StartsWith('assets')) { $root } else { Join-Path $root Codebase }
    $target = Join-Path $classes.FullName $resource
    [IO.Directory]::CreateDirectory((Split-Path $target)) | Out-Null
    Copy-Item -LiteralPath (Join-Path $sourceRoot $resource) -Destination $target
}
& jar --create --date=2024-01-01T00:00:00Z --file "$build/SecurePassVault.jar" --main-class AppLauncher -C $classes.FullName .
if ($LASTEXITCODE) { throw 'JAR creation failed' }
[IO.Directory]::CreateDirectory($OutputDirectory) | Out-Null
Copy-Item -LiteralPath "$build/SecurePassVault.jar" -Destination (Join-Path $OutputDirectory SecurePassVault.jar) -Force
Write-Host "Built SecurePassVault.jar from $($sources.Count) source files."
