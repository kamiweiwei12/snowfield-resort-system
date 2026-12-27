#requires -Version 7.2
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot/../..").Path
$OutputEncoding = [Text.UTF8Encoding]::new($false)
$container = $server = $web = $null
Push-Location $root
try {
    foreach ($tool in 'java','javac','node','npm.cmd','docker') {
        if (!(Get-Command $tool -ErrorAction SilentlyContinue)) {
            throw "找不到 $tool，请按 README 安装依赖后重新打开终端。"
        }
    }
    $engine = docker info --format '{{.OSType}}' 2>$null
    if ($LASTEXITCODE -or $engine -ne 'linux') {
        throw '请先启动 Docker Desktop，切换到 Linux 容器并等待引擎就绪，然后重新运行。'
    }
    foreach ($port in 8098,5188) {
        if ($port -in [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners().Port) {
            throw "Port $port is busy"
        }
    }
    Set-Location frontend
    npm.cmd ci --no-audit --no-fund --prefer-offline
    if ($LASTEXITCODE) { throw 'npm ci failed' }
    npm.cmd run build
    if ($LASTEXITCODE) { throw 'Frontend build failed' }
    Set-Location ../backend
    .\mvnw.cmd '-Dmaven.test.skip=true' package
    if ($LASTEXITCODE) { throw 'Backend build failed' }
    $env:POSTGRES_PASSWORD = [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(24))
    $container = docker run --rm -d --name snowfield-course -e POSTGRES_PASSWORD -e POSTGRES_DB=snowfield_course -p 127.0.0.1::5432 postgres:16-alpine
    if ($LASTEXITCODE -or $container -notmatch '^[a-f0-9]{64}$') { $container = $null; throw 'Database startup failed' }
    $port = (docker port $container 5432/tcp).Split(':')[-1]
    $env:SNOWFIELD_DB_URL = "jdbc:postgresql://127.0.0.1:$port/snowfield_course"
    $env:SNOWFIELD_DB_USER = 'postgres'
    $env:SNOWFIELD_DB_PASSWORD = $env:POSTGRES_PASSWORD
    $env:SNOWFIELD_JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(64))
    $env:SNOWFIELD_CORS_ALLOWED_ORIGIN = 'http://localhost:5188'
    $server = Start-Process java -ArgumentList '-jar','target/snowfield-backend-0.0.1-SNAPSHOT.jar','--server.address=127.0.0.1','--server.port=8098' -WindowStyle Hidden -RedirectStandardOutput target/course.log -PassThru
    $ready = $false
    foreach ($i in 1..90) {
        Start-Sleep 1
        if ($server.HasExited) { break }
        try {
            $null = Invoke-RestMethod http://127.0.0.1:8098/api/v1/health -TimeoutSec 2
            $ready = $true
            break
        } catch { continue }
    }
    if (!$ready) { throw 'See backend/target/course.log' }
    Get-Content -Raw "$PSScriptRoot/course-demo.sql" | docker exec -i -e PGCLIENTENCODING=UTF8 $container psql -X -U postgres -d snowfield_course
    if ($LASTEXITCODE) { throw 'Demo import failed' }
    $env:SNOWFIELD_DB_PASSWORD = $env:SNOWFIELD_JWT_SECRET = $env:POSTGRES_PASSWORD = $null
    Set-Location ../frontend
    $env:VITE_API_PROXY_TARGET = 'http://127.0.0.1:8098'
    $web = Start-Process node -ArgumentList 'node_modules/vite/bin/vite.js','preview','--strictPort','--port','5188' -WindowStyle Hidden -PassThru
    Start-Sleep 2
    $null = Invoke-RestMethod http://localhost:5188/api/v1/health -TimeoutSec 5
    Write-Host 'Open http://localhost:5188/   Ctrl+C to exit and discard the temporary database.'
    while (!$web.HasExited -and !$server.HasExited) { Start-Sleep 2 }
} finally {
    foreach ($proc in $web,$server) {
        if ($proc -and !$proc.HasExited) { $proc.Kill() }
    }
    if ($container) { docker stop $container | Out-Null }
    Pop-Location
}
