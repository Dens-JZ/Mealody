# 从本地后台原型生成 Netlify 部署包（与 sync-public.ps1 同级，发布到 /admin/）
$root = Split-Path -Parent $PSScriptRoot
$src = Join-Path $root 'docs\原型\admin-prototype-draft.html'
$destDir = Join-Path $PSScriptRoot 'admin'
$dest = Join-Path $destDir 'index.html'
if (-not (Test-Path $src)) { throw "Source not found: $src" }
New-Item -ItemType Directory -Force -Path $destDir | Out-Null

$html = [System.IO.File]::ReadAllText($src, [System.Text.Encoding]::UTF8)
$html = $html -replace '<title>[^<]+</title>', '<title>食序 Mealody · 运营后台原型（公网演示）</title>'
[System.IO.File]::WriteAllText($dest, $html, [System.Text.UTF8Encoding]::new($false))
Write-Host "Wrote $dest"
Write-Host "公网路径: /admin/ （站点根目录仍为小程序原型 index.html）"