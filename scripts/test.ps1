$ErrorActionPreference = 'Stop'
& "$PSScriptRoot/build.ps1"
$classes = Join-Path $PSScriptRoot '../out/classes'
& javac --release 17 -encoding UTF-8 -cp $classes -d $classes "$PSScriptRoot/../test/BankTest.java"
if ($LASTEXITCODE -ne 0) { throw 'Ошибка компиляции тестов' }
& java "-Dstdout.encoding=$([Console]::OutputEncoding.WebName)" -cp $classes BankTest
if ($LASTEXITCODE -ne 0) { throw 'Проверка банка завершилась с ошибкой' }
