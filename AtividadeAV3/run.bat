@echo off
rem Uso:  run.bat                 -> compila e roda todos os testes, salvando as saídas em saidas\
rem       run.bat [-t] arq.mini   -> analisa os arquivos informados (-t lista também os tokens)
setlocal
chcp 65001 >nul
cd /d "%~dp0"
call "%~dp0build.bat" >nul 2>&1 || (echo *** Build falhou, rode build.bat para ver o erro *** & exit /b 1)

if not "%~1"=="" (
  java -jar analisador.jar %*
  exit /b
)

if not exist saidas mkdir saidas
for %%d in (validos invalidos) do (
  for %%f in (testes\%%d\*.mini) do (
    java -jar analisador.jar "%%f" > "saidas\%%d_%%~nf.txt"
    type "saidas\%%d_%%~nf.txt"
  )
)
echo Saídas salvas em saidas\
