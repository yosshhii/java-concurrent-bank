$ErrorActionPreference = 'Stop'
& "$PSScriptRoot/build.ps1"
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    & java "-Dstdout.encoding=$([Console]::OutputEncoding.WebName)" -cp out/classes Main @args
    if ($LASTEXITCODE -ne 0) { throw 'Ошибка выполнения программы' }
} finally {
    Pop-Location
}
