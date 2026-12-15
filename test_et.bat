@echo off
chcp 65001 >nul
setlocal EnableDelayedExpansion

echo [1/2] Java kaynak dosyalari derleniyor...
if not exist "out" mkdir "out"

dir /s /b src\*.java > .kaynaklar.txt
javac -encoding UTF-8 -d out @.kaynaklar.txt
set HATA=%ERRORLEVEL%
del .kaynaklar.txt >nul 2>&1

if not "%HATA%"=="0" (
    echo Derleme hatasi olustu!
    pause
    exit /b %HATA%
)

echo [2/2] 5 test senaryosu dogrulaniyor...
java -Dfile.encoding=UTF-8 -cp out depremsimulatoru.test.TestDogrulama
