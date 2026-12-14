@echo off
REM ============================================================
REM  Modo desenvolvimento: abre duas janelas
REM   - Quarkus dev (API em http://localhost:8080, recarrega ao salvar .java)
REM   - Angular  (ng serve em http://localhost:4200, recarrega ao salvar .ts/.css)
REM  Use http://localhost:4200 no navegador. O ng serve repassa /api para o Quarkus
REM  (frontend/proxy.conf.json), por isso o cookie do JWT funciona.
REM ============================================================
cd /d "%~dp0"
start "Quarkus (API)" cmd /k "mvnw.cmd quarkus:dev"
cd frontend
if not exist node_modules call npm install
start "Angular" cmd /k "npm start"
