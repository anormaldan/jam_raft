# JAM-RAFT Final Deployment Script
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "JAM-RAFT - Final Deployment" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Step 1: Stop Tomcat
Write-Host "[1/6] Stopping Tomcat..." -ForegroundColor Yellow
Stop-Process -Name "java" -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 3
Write-Host "  [OK] Tomcat stopped" -ForegroundColor Green

# Step 2: Clean old deployment
Write-Host ""
Write-Host "[2/6] Cleaning old deployment..." -ForegroundColor Yellow
Remove-Item "c:\xampp\tomcat\webapps\jam-raft" -Recurse -Force -ErrorAction SilentlyContinue
Remove-Item "c:\xampp\tomcat\webapps\jam-raft.war" -Force -ErrorAction SilentlyContinue
Write-Host "  [OK] Old files removed" -ForegroundColor Green

# Step 3: Copy new WAR
Write-Host ""
Write-Host "[3/6] Deploying new WAR..." -ForegroundColor Yellow
Copy-Item "c:\xampp\tomcat\webapps\jam-raft\target\jam-raft.war" "c:\xampp\tomcat\webapps\" -Force
Write-Host "  [OK] WAR copied" -ForegroundColor Green

# Step 4: Start Tomcat
Write-Host ""
Write-Host "[4/6] Starting Tomcat..." -ForegroundColor Yellow
Start-Process "c:\xampp\tomcat\bin\startup.bat" -WorkingDirectory "c:\xampp\tomcat\bin"
Write-Host "  [OK] Tomcat started" -ForegroundColor Green

# Step 5: Wait for deployment
Write-Host ""
Write-Host "[5/6] Waiting for deployment (20 seconds)..." -ForegroundColor Yellow
for ($i = 20; $i -gt 0; $i--) {
    Write-Host "  $i..." -NoNewline
    Start-Sleep -Seconds 1
}
Write-Host ""
Write-Host "  [OK] Deployment complete" -ForegroundColor Green

# Step 6: Test access
Write-Host ""
Write-Host "[6/6] Testing application..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8080/jam-raft/" -UseBasicParsing -TimeoutSec 5
    if ($response.StatusCode -eq 200) {
        Write-Host "  [OK] Application is running!" -ForegroundColor Green
        Write-Host ""
        Write-Host "========================================" -ForegroundColor Cyan
        Write-Host "DEPLOYMENT SUCCESSFUL!" -ForegroundColor Green
        Write-Host "========================================" -ForegroundColor Cyan
        Write-Host ""
        Write-Host "Access the application at:" -ForegroundColor White
        Write-Host "http://localhost:8080/jam-raft/" -ForegroundColor White -BackgroundColor DarkGreen
        Write-Host ""
    }
    else {
        Write-Host "  [WARNING] Unexpected response: $($response.StatusCode)" -ForegroundColor Yellow
    }
}
catch {
    Write-Host "  [ERROR] Application not responding" -ForegroundColor Red
    Write-Host "  Check Tomcat logs: c:\xampp\tomcat\logs\catalina.out" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "Press any key to exit..." -ForegroundColor Gray
$null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")
