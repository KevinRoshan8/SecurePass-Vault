param([switch]$Ui, [string]$AppJar, [string]$Runtime, [string]$JUnitClasspath = $env:JUNIT4_CLASSPATH)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
if (-not $JUnitClasspath) {
    $plugins = Get-ChildItem "$env:USERPROFILE/.vscode/extensions/redhat.java-*/server/plugins/org.junit_4.13.2*.jar" | Select-Object -Last 1
    if (-not $plugins) { throw 'Set JUNIT4_CLASSPATH to JUnit 4.13.2 and Hamcrest JAR paths separated by a semicolon.' }
    $hamcrest = Get-ChildItem $plugins.DirectoryName -Filter 'org.hamcrest_*.jar' | Select-Object -First 1
    $JUnitClasspath = "$($plugins.FullName);$($hamcrest.FullName)"
}
if (-not $AppJar) {
    & "$PSScriptRoot/build_jar.ps1"
    $AppJar = "$root/build/jar/SecurePassVault.jar"
}
$run = (New-Item -Type Directory -Path "$root/build/tests-$([guid]::NewGuid().ToString('N'))").FullName
$fx = "$root/javafx-sdk-21.0.2/lib"
$cp = "$run;$AppJar;$JUnitClasspath"
& javac --release 21 -encoding UTF-8 --module-path $fx --add-modules javafx.controls -cp $cp -d $run (Get-ChildItem "$root/tests" -Filter *.java).FullName
if ($LASTEXITCODE) { throw 'Test compilation failed' }
Push-Location $run
try {
    $java = if ($Runtime) { "$Runtime/bin/java.exe" } else { 'java' }
    $mods = if ($Runtime) { @('--add-modules','javafx.controls') } else { @('--module-path',$fx,'--add-modules','javafx.controls') }
    & $java @mods "-Dvault.file=$run/fixture.dat" '-Dvault.network=false' '-Dvault.ephemeral=true' -cp $cp org.junit.runner.JUnitCore VaultRegressionTest
    if ($LASTEXITCODE) { throw 'Regression suite failed' }
    if ($Ui) {
        & $java @mods -cp $cp DesktopSmoke
        if ($LASTEXITCODE) { throw 'JavaFX smoke failed' }
    }
} finally { Pop-Location }
