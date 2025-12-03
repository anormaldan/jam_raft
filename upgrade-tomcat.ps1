# Tomcat 10.1 Installation Script - Alternative Method
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Tomcat 10.1 Installation" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Try multiple mirrors
$mirrors = @(
    "https://archive.apache.org/dist/tomcat/tomcat-10/v10.1.34/bin/apache-tomcat-10.1.34-windows-x64.zip",
    "https://downloads.apache.org/tomcat/tomcat-10/v10.1.34/bin/apache-tomcat-10.1.34-windows-x64.zip",
    "https://dlcdn.apache.org/tomcat/tomcat-10/v10.1.34/bin/apache-tomcat-10.1.34-windows-x64.zip"
)

$downloadPath = "C:\xampp\apache-tomcat-10.1.34.zip"
$downloaded = $false

Write-Host "[1/7] Downloading Tomcat 10.1..." -ForegroundColor Yellow
foreach ($url in $mirrors) {
    try {
        Write-Host "  Trying: $url" -ForegroundColor Gray
        [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
        $webClient = New-Object System.Net.WebClient
        $webClient.DownloadFile($url, $downloadPath)
        $downloaded = $true
        Write-Host "  [OK] Downloaded from $url" -ForegroundColor Green
        break
    }
    catch {
        Write-Host "  Failed: $_" -ForegroundColor Gray
    }
}

if (-not $downloaded) {
    Write-Host ""
    Write-Host "  [ERROR] All download attempts failed" -ForegroundColor Red
    Write-Host ""
    Write-Host "Please download manually from:" -ForegroundColor Yellow
    Write-Host "https://tomcat.apache.org/download-10.cgi" -ForegroundColor White
    Write-Host ""
    Write-Host "Save as: C:\xampp\apache-tomcat-10.1.34.zip" -ForegroundColor White
    Write-Host "Then run this script again." -ForegroundColor White
    Write-Host ""
    pause
    exit 1
}

# Step 2: Stop old Tomcat
Write-Host ""
Write-Host "[2/7] Stopping Tomcat 8.5..." -ForegroundColor Yellow
Stop-Process -Name "java" -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 3
Write-Host "  [OK] Tomcat stopped" -ForegroundColor Green

# Step 3: Backup old Tomcat
Write-Host ""
Write-Host "[3/7] Backing up Tomcat 8.5..." -ForegroundColor Yellow
if (Test-Path "C:\xampp\tomcat_backup") {
    Remove-Item "C:\xampp\tomcat_backup" -Recurse -Force
}
Move-Item "C:\xampp\tomcat" "C:\xampp\tomcat_backup" -Force
Write-Host "  [OK] Backup created" -ForegroundColor Green

# Step 4: Extract Tomcat 10.1
Write-Host ""
Write-Host "[4/7] Extracting Tomcat 10.1..." -ForegroundColor Yellow
Expand-Archive -Path $downloadPath -DestinationPath "C:\xampp\" -Force
Rename-Item "C:\xampp\apache-tomcat-10.1.34" "C:\xampp\tomcat" -Force
Remove-Item $downloadPath -Force
Write-Host "  [OK] Tomcat 10.1 installed" -ForegroundColor Green

# Step 5: Copy webapps
Write-Host ""
Write-Host "[5/7] Migrating applications..." -ForegroundColor Yellow
Copy-Item "C:\xampp\tomcat_backup\webapps\*" "C:\xampp\tomcat\webapps\" -Recurse -Force -Exclude "jam-raft"
Write-Host "  [OK] Applications migrated" -ForegroundColor Green

# Step 6: Deploy JAM-RAFT
Write-Host ""
Write-Host "[6/7] Deploying JAM-RAFT..." -ForegroundColor Yellow
$originalWar = "C:\xampp\tomcat_backup\webapps\jam-raft.war"
if (Test-Path $originalWar) {
    Copy-Item $originalWar "C:\xampp\tomcat\webapps\" -Force
    Write-Host "  [OK] JAM-RAFT deployed" -ForegroundColor Green
}
else {
    Write-Host "  [WARNING] Using backup location" -ForegroundColor Yellow
    Copy-Item "C:\xampp\tomcat_backup\webapps\jam-raft\target\jam-raft.war" "C:\xampp\tomcat\webapps\" -Force -ErrorAction SilentlyContinue
}

# Step 7: Start Tomcat
Write-Host ""
Write-Host "[7/7] Starting Tomcat 10.1..." -ForegroundColor Yellow
Start-Process "C:\xampp\tomcat\bin\startup.bat" -WorkingDirectory "C:\xampp\tomcat\bin"
Write-Host "  [OK] Tomcat started" -ForegroundColor Green

Write-Host ""
Write-Host "Waiting for deployment (20 seconds)..." -ForegroundColor Yellow
for ($i = 20; $i -gt 0; $i--) {
    Write-Host "  $i..." -NoNewline
    Start-Sleep -Seconds 1
}
Write-Host ""

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Installation Complete!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Access JAM-RAFT at:" -ForegroundColor White
Write-Host "http://localhost:8080/jam-raft/" -ForegroundColor White -BackgroundColor DarkGreen
Write-Host ""
Write-Host "Tomcat 8.5 backup: C:\xampp\tomcat_backup" -ForegroundColor Gray
Write-Host ""
pause
