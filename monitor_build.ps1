$ErrorActionPreference = "Stop"

# 1. 动态解析仓库信息与 Token
$configContent = Get-Content "config.gradle" -Raw -Encoding UTF8
$owner = [regex]::Match($configContent, 'githubOwner\s*=\s*"([^"]+)"').Groups[1].Value.Trim()
$repo = [regex]::Match($configContent, 'githubRepo\s*=\s*"([^"]+)"').Groups[1].Value.Trim()
$fullRepo = "$owner/$repo"

$token = ""
if (Test-Path ".github_token") { $token = (Get-Content ".github_token").Trim() }

$targetSha = (Get-Content .last_commit_sha).Trim()
$url = "https://api.github.com/repos/$fullRepo/actions/runs?per_page=5"

$headers = @{
    "Accept" = "application/vnd.github.v3+json"
    "User-Agent" = "PowerShell-AI-Workflow"
}
if (-not [string]::IsNullOrEmpty($token)) { $headers.Add("Authorization", "Bearer $token") }

Write-Host "⏳ 正在动态为您建立云端打包监控通道 (仓库: $fullRepo)..." -ForegroundColor Yellow
Write-Host "🎯 目标 Commit SHA: $targetSha" -ForegroundColor Yellow

$maxRetries = 40
$attempt = 0
while ($attempt -lt $maxRetries) {
    $attempt++
    try {
        $response = Invoke-RestMethod -Uri $url -Headers $headers -Method Get
        $run = $response.workflow_runs | Where-Object { $_.head_sha -eq $targetSha } | Select-Object -First 1
        
        if ($null -eq $run) {
            Write-Host "云端正在排队初始化中 ($attempt/$maxRetries)..."
            Start-Sleep -Seconds 10
            continue
        }
        
        $runId = $run.id
        if ($run.status -eq "completed") {
            if (Test-Path .last_commit_sha) { Remove-Item .last_commit_sha }
            
            if ($run.conclusion -eq "success") {
                Write-Host "`n=========================================" -ForegroundColor Green
                Write-Host " 🎉 恭喜！云端已全自动打包编译并签名成功！" -ForegroundColor Green
                Write-Host " 🚀 产物已顺利以英文无乱码格式发布至 Release 附件中。" -ForegroundColor Green
                Write-Host " 🔗 产物详情与下载页面: $($run.html_url)" -ForegroundColor Green
                Write-Host "=========================================" -ForegroundColor Green
                break
            } else {
                Write-Host "`n❌ 警告！GitHub Actions 打包失败！编译结论为: $($run.conclusion)" -ForegroundColor Red
                Write-Host "🔍 正在抓取云端编译报错日志，启动故障自愈..." -ForegroundColor Yellow
                
                $jobsUrl = "https://api.github.com/repos/$fullRepo/actions/runs/$runId/jobs"
                $jobsResponse = Invoke-RestMethod -Uri $jobsUrl -Headers $headers -Method Get
                $failedJob = $jobsResponse.jobs | Where-Object { $_.conclusion -eq "failure" } | Select-Object -First 1
                
                if ($null -ne $failedJob) {
                    Write-Host "定位到失败的 Job 名称: $($failedJob.name) (ID: $($failedJob.id))`n"
                    $logUrl = "https://api.github.com/repos/$fullRepo/actions/jobs/$($failedJob.id)/logs"
                    
                    try {
                        # 处理重定向跳转，并在重定向跳转时主动剥离 token，防止 AWS S3 CDN 400 鉴权失败
                        $webResponse = Invoke-WebRequest -Uri $logUrl -Headers $headers -MaximumRedirection 0 -ErrorAction SilentlyContinue
                        $redirectUrl = $webResponse.Headers.Location
                        if ($null -ne $redirectUrl) {
                            $logs = Invoke-RestMethod -Uri $redirectUrl -Method Get
                        } else {
                            $logs = Invoke-RestMethod -Uri $logUrl -Headers $headers -Method Get
                        }
                    } catch {
                        if (-not [string]::IsNullOrEmpty($token)) {
                            $logs = curl.exe -L -s -H "Authorization: Bearer $token" $logUrl
                        } else {
                            $logs = curl.exe -L -s $logUrl
                        }
                    }

                    if ($logs) {
                        $logLines = $logs -split "`n"
                        Write-Host "--- 📄 截取 GitHub 云编译报错日志后 50 行 ---" -ForegroundColor Red
                        $logLines | Select-Object -Last 50
                        Write-Host "--------------------------------------------" -ForegroundColor Red
                    }
                }
                exit 1
            }
        }
        Write-Host "云端正在进行编译 (当前状态: $($run.status))... 10秒后重新查询..."
        Start-Sleep -Seconds 10
    } catch {
        Write-Host "连接 GitHub API 时发生网络波动，5秒后重试..."
        Start-Sleep -Seconds 5
    }
}
