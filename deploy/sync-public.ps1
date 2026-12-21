# 从本地评审版原型生成公网 / 手机端部署包（无左侧导航、无页面说明面板）
$root = Split-Path -Parent $PSScriptRoot
$src = Join-Path $root 'docs\原型\mealody-prototype.html'
$dest = Join-Path $PSScriptRoot 'index.html'
if (-not (Test-Path $src)) { throw "Source not found: $src" }

$html = [System.IO.File]::ReadAllText($src)

$html = $html -replace '<body>', '<body class="public-deploy">'

$html = $html -replace '<title>[^<]+</title>', '<title>食序 Mealody · 产品原型演示</title>'

$publicCss = @'

  /* 公网部署：仅手机画板，隐藏评审用导航与说明（本地原型保留） */
  body.public-deploy{
    padding:0;gap:0;margin:0;min-height:100vh;min-height:100dvh;
    background:var(--paper);display:flex;align-items:stretch;justify-content:center;
  }
  body.public-deploy .rail,
  body.public-deploy .notes,
  body.public-deploy .show-notes,
  body.public-deploy .tip{display:none!important}
  body.public-deploy .phone{
    width:100%;max-width:100%;height:100vh;height:100dvh;
    border-radius:0;box-shadow:none;margin:0;
  }
  body.public-deploy .statusbar{padding-top:env(safe-area-inset-top,0)}
  body.public-deploy .viewport{bottom:env(safe-area-inset-bottom,0)}
  @media (min-width:431px){
    body.public-deploy{align-items:center;background:#EFE9DE}
    body.public-deploy .phone{max-width:430px;height:min(812px,100dvh);border-radius:44px;box-shadow:0 0 0 10px #1E1B18,0 0 0 11px #3A352F,0 40px 80px -20px rgba(30,27,24,.35)}
  }
'@

$html = $html -replace '</style>', ($publicCss + "`n</style>")
[System.IO.File]::WriteAllText($dest, $html, [System.Text.UTF8Encoding]::new($false))
Write-Host "Wrote $dest"