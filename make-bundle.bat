@echo off
setlocal
rem 반입 파일 만들기 -> export\ 폴더
rem   cutover-<날짜>.bundle : git 이력 (지난 반입 이후 커밋만. 처음이거나 --full 이면 전체)
rem   cutover-<날짜>.zip    : cutover 모듈 폴더만 (git 없이 폴더 교체용)
rem 사용: make-bundle.bat          변경분만
rem       make-bundle.bat --full   전체 (반입 쪽에서 bundle 하나를 놓쳤을 때)
rem 지난 반입 시점은 태그 last-export 로 기억하고, 원격(origin)에 push 합니다.
chcp 65001 >nul
cd /d "%~dp0"
if "%BR%"=="" set BR=main
set TAG=last-export
if "%REMOTE%"=="" set REMOTE=origin
git fetch -q -f %REMOTE% refs/tags/%TAG%:refs/tags/%TAG% >nul 2>&1

for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd-HHmm"') do set STAMP=%%i
for /f %%i in ('git status --porcelain --untracked-files=no') do (echo 커밋하지 않은 변경이 있습니다. 반입 파일에는 커밋된 내용만 들어갑니다. & goto :checked)
:checked

set RANGE=%BR%
if "%~1"=="--full" goto :make
git rev-parse -q --verify refs/tags/%TAG% >nul 2>&1 || goto :make
for /f %%i in ('git rev-parse %TAG%^^{commit}') do set T=%%i
for /f %%i in ('git rev-parse %BR%') do set H=%%i
if "%T%"=="%H%" (echo 지난 반입 이후 새 커밋이 없습니다. & exit /b 0)
set RANGE=%TAG%..%BR%

:make
if not exist export mkdir export
git bundle create export\cutover-%STAMP%.bundle %RANGE% || exit /b 1
git archive --format=zip -o export\cutover-%STAMP%.zip %BR% cutover || exit /b 1
git tag -f %TAG% %BR% >nul
git push -q -f %REMOTE% refs/tags/%TAG% >nul 2>&1 && (echo 태그 %TAG% 를 %REMOTE% 에 push 했습니다.) || (echo 태그 %TAG% 를 %REMOTE% 에 push 하지 못했습니다. 나중에: git push -f %REMOTE% refs/tags/%TAG%)
echo.
echo 만든 파일 (범위: %RANGE%)
dir /b export\cutover-%STAMP%.*
