@echo off
REM ============================================================
REM  Meu Extrato - compila (Angular + Quarkus) e inicia em http://localhost:8080
REM  Precisa do Java 21+ e do Node.js 20+ instalados.
REM ============================================================
cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 ( echo [ERRO] Java nao encontrado. Instale o Java 21: https://adoptium.net & pause & exit /b 1 )
where npm >nul 2>nul
if errorlevel 1 ( echo [ERRO] Node.js nao encontrado. Instale: https://nodejs.org & pause & exit /b 1 )

if not exist "target\quarkus-app\quarkus-run.jar" (
  echo [1/2] Compilando o frontend Angular...
  pushd frontend
  if not exist node_modules call npm install
  call npm run build
  if errorlevel 1 ( popd & echo [ERRO] Falha no build do Angular. & pause & exit /b 1 )
  popd

  echo [2/2] Compilando o backend Quarkus...
  call mvnw.cmd -B -DskipTests package
  if errorlevel 1 ( echo [ERRO] Falha no build do Quarkus. & pause & exit /b 1 )
)

echo.
echo  Site rodando em:  http://localhost:8080
echo  Para parar: feche esta janela ou aperte Ctrl+C.
echo  Para recompilar depois de mudar o codigo: apague a pasta "target".
echo.
start "" cmd /c "timeout /t 5 /nobreak >nul & start http://localhost:8080"
java -jar target\quarkus-app\quarkus-run.jar
pause
