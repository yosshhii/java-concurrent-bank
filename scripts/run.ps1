$ErrorActionPreference = 'Stop'
& "$PSScriptRoot/build.ps1"
& java -cp "$PSScriptRoot/../out/classes" Main @args
if ($LASTEXITCODE -ne 0) { throw 'Ошибка выполнения программы' }
