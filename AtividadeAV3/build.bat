@echo off
rem Gera o lexer (JFlex) e o parser (CUP), compila tudo e monta analisador.jar
setlocal
cd /d "%~dp0"
set JFLEX=lib\jflex-full-1.9.1.jar
set CUP=lib\java-cup-11b-20160615-3.jar

if exist gerado rmdir /s /q gerado
if exist build rmdir /s /q build
mkdir gerado\analisador build

echo [1/4] JFlex: spec\Lexer.flex -^> gerado\analisador\Lexer.java
java -jar %JFLEX% --encoding UTF-8 -q -d gerado\analisador spec\Lexer.flex || goto falhou

echo [2/4] CUP: spec\Parser.cup -^> gerado\analisador\Parser.java e Sym.java
java -cp %CUP% java_cup.Main -destdir gerado\analisador -parser Parser -symbols Sym -expect 0 spec\Parser.cup || goto falhou

echo [3/4] javac
javac -encoding UTF-8 --release 11 -nowarn -cp %CUP% -d build gerado\analisador\*.java src\analisador\*.java src\analisador\ast\*.java src\analisador\semantico\*.java || goto falhou

echo [4/4] analisador.jar (inclui o runtime do CUP, roda sozinho)
pushd build
jar xf ..\%CUP% java_cup/runtime
popd
jar --create --file analisador.jar --main-class analisador.Main -C build . || goto falhou

echo Pronto: java -jar analisador.jar arquivo.mini
exit /b 0

:falhou
echo *** Build falhou ***
exit /b 1
