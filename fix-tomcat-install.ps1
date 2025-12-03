# Fix Tomcat 10.1 Installation
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Fixing Tomcat 10.1 Installation" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Stop Tomcat
Write-Host "[1/6] Stopping Tomcat..." -ForegroundColor Yellow
Stop-Process -Name "java" -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 3
Write-Host "  [OK]" -ForegroundColor Green

# Backup old Tomcat
Write-Host ""
Write-Host "[2/6] Backing up Tomcat 8.5..." -ForegroundColor Yellow
if (Test-Path "C:\xampp\tomcat") {
    Rename-Item "C:\xampp\tomcat" "C:\xampp\tomcat-8.5.96-backup" -Force
    Write-Host "  [OK] Backed up to C:\xampp\tomcat-8.5.96-backup" -ForegroundColor Green
}

# Activate Tomcat 10.1
Write-Host ""
Write-Host "[3/6] Activating Tomcat 10.1..." -ForegroundColor Yellow
if (Test-Path "C:\xampp\apache-tomcat-10.1.34") {
    Rename-Item "C:\xampp\apache-tomcat-10.1.34" "C:\xampp\tomcat" -Force
    Write-Host "  [OK] Tomcat 10.1 activated" -ForegroundColor Green
}
else {
    Write-Host "  [ERROR] Tomcat 10.1 not found!" -ForegroundColor Red
    pause
    exit 1
}

# Copy webapps from backup
Write-Host ""
Write-Host "[4/6] Migrating applications..." -ForegroundColor Yellow
Copy-Item "C:\xampp\tomcat-8.5.96-backup\webapps\*" "C:\xampp\tomcat\webapps\" -Recurse -Force -Exclude "jam-raft"
Write-Host "  [OK]" -ForegroundColor Green

# Deploy JAM-RAFT
Write-Host ""
Write-Host "[5/6] Deploying JAM-RAFT..." -ForegroundColor Yellow
Copy-Item "C:\xampp\tomcat-8.5.96-backup\webapps\jam-raft\target\jam-raft.war" "C:\xampp\tomcat\webapps\" -Force
Write-Host "  [OK]" -ForegroundColor Green

# Start Tomcat
Write-Host ""
Write-Host "[6/6] Starting Tomcat 10.1..." -ForegroundColor Yellow
Start-Process "C:\xampp\tomcat\bin\startup.bat" -WorkingDirectory "C:\xampp\tomcat\bin"
Write-Host "  [OK]" -ForegroundColor Green

# Wait
Write-Host ""
Write-Host "Waiting for deployment (20 seconds)..." -ForegroundColor Yellow
for ($i = 20; $i -gt 0; $i--) {
    Write-Host "  $i..." -NoNewline
    Start-Sleep -Seconds 1
}
Write-Host ""

# Test
Write-Host ""
Write-Host "Testing..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8080/jam-raft/" -UseBasicParsing -TimeoutSec 5
    if ($response.StatusCode -eq 200) {
        Write-Host ""
        Write-Host "========================================" -ForegroundColor Cyan
        Write-Host "SUCCESS!" -ForegroundColor Green
        Write-Host "========================================" -ForegroundColor Cyan
        Write-Host ""
        Write-Host "JAM-RAFT is running on Tomcat 10.1!" -ForegroundColor Green
        Write-Host "http://localhost:8080/jam-raft/" -ForegroundColor White -BackgroundColor DarkGreen
    }
}
catch {
    Write-Host "  Try manually: http://localhost:8080/jam-raft/" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "Tomcat 8.5 backup: C:\xampp\tomcat-8.5.96-backup" -ForegroundColor Gray
Write-Host ""
pause
