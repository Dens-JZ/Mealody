# 生成公网部署包：小程序（/）+ 运营后台（/admin/）
& (Join-Path $PSScriptRoot 'sync-public.ps1')
& (Join-Path $PSScriptRoot 'sync-admin.ps1')