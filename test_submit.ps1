#!/usr/bin/env pwsh
$json = '{"source":"magnet:?xt=urn:btih:1234567890abcdef1234567890abcdef12345678"}'
$result = Invoke-WebRequest -Uri "http://127.0.0.1:8081/api/v1/torrents" -Method Post -Body $json -ContentType "application/json"
Write-Output "STATUS: $($result.StatusCode)"
Write-Output $result.Content