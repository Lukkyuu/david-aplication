# Levanta ambos microservicios Spring Boot de PrestaAula en ventanas separadas
$backendDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Write-Host "Iniciando ms-equipos (puerto 8081) y ms-prestamos (puerto 8082)..." -ForegroundColor Cyan

Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$backendDir'; .\gradlew.bat :ms-equipos:bootRun"
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$backendDir'; .\gradlew.bat :ms-prestamos:bootRun"

Write-Host "Microservicios lanzados:" -ForegroundColor Green
Write-Host "  - ms-equipos:   http://localhost:8081/api/equipos/health (H2: http://localhost:8081/h2-console)"
Write-Host "  - ms-prestamos: http://localhost:8082/api/prestamos/health (H2: http://localhost:8082/h2-console)"
