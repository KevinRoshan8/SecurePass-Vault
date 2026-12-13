param([string]$InstallDirectory = "$env:LOCALAPPDATA/SecurePassVault")
$ErrorActionPreference = 'Stop'
foreach ($required in 'SecurePassVault.exe','app/SecurePassVault.jar','runtime/bin/java.exe','runtime/bin/glass.dll','runtime/bin/prism_d3d.dll') {
    if (-not (Test-Path -LiteralPath (Join-Path $InstallDirectory $required))) { throw "Missing $required" }
}
& "$PSScriptRoot/run_tests.ps1" -AppJar "$InstallDirectory/app/SecurePassVault.jar" -Runtime "$InstallDirectory/runtime"
