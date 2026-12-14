@echo off
REM ============================================================
REM  Meu Extrato - inicia em http://localhost:8080
REM  Se o projeto ja estiver compilado (pasta target), so precisa de Java.
REM  Usa o Java da pasta "java" (copia portatil) se ela existir;
REM  senao, o Java 21 instalado no computador.
REM  Para compilar de novo, precisa tambem do Node.js e de internet.
REM ============================================================
cd /d "%~dp0"

if exist "%~dp0java\bin\java.exe" (
  set "JAVA_HOME=%~dp0java"
  set "PATH=%~dp0java\bin;%PATH%"
)

where java >nul 2>nul
if errorlevel 1 ( echo [ERRO] Java nao encontrado. Instale o Java 21: https://adoptium.net & pause & exit /b 1 )

if not exist "target\quarkus-app\quarkus-run.jar" (
  where npm >nul 2>nul
  if errorlevel 1 ( echo [ERRO] Para compilar e preciso o Node.js: https://nodejs.org & pause & exit /b 1 )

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
