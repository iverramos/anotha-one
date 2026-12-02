@echo off
rem Build and run. Run from the project root.
cd /d "%~dp0"
if not exist out mkdir out
(for /r src %%i in (*.java) do @echo "%%i") > out\run_sources.txt
javac -encoding UTF-8 -d out @out\run_sources.txt
if errorlevel 1 (
  echo.
  echo Compilation failed. See errors above.
  pause
  exit /b 1
)
java -cp out Main
if errorlevel 1 pause
