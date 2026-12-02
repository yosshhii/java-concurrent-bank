$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$classes = Join-Path $root 'out/classes'
$files = (Get-ChildItem -LiteralPath (Join-Path $root 'src') -Filter '*.java' -File).FullName
New-Item -ItemType Directory -Force -Path $classes | Out-Null
& javac --release 17 -encoding UTF-8 -d $classes $files
if ($LASTEXITCODE -ne 0) { throw 'Ошибка компиляции проекта' }
