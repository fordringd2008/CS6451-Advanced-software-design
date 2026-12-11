@echo off
REM Starts the official MicroValid program (Cojocaru et al., 2019) that we used on 4 Dec 2026
REM to score the 63 step-3 candidates. Source: github.com/michelcojocaru/MasterProject,
REM branch master, commit 1a0fb49 (17 Jun 2019). Needs Git and Docker.
REM When it has started, open http://localhost:8040 and follow "How to re-run" in README.md.
set LOG=%~dp0microvalid_run_log.txt
echo ===== git clone ===== > "%LOG%"
REM D:\MicroValid is the folder used on Kewei's Windows PC. Change it to another folder if needed.
REM On a Mac, change D:\MicroValid to a Mac path (for example ~/MicroValid). A .bat file does not run
REM on a Mac, so run the same git and docker commands in Terminal instead (see README.md).
if not exist D:\MicroValid git clone https://github.com/michelcojocaru/MasterProject.git D:\MicroValid >> "%LOG%" 2>&1
REM Use the exact version we tested. This also runs when D:\MicroValid already exists.
git -C D:\MicroValid checkout 1a0fb49 >> "%LOG%" 2>&1
echo ===== start container ===== >> "%LOG%"
docker rm -f microvalid >> "%LOG%" 2>&1
REM On a Mac, change D:\MicroValid in the -v option below to the same Mac path as above.
docker run -d --name microvalid -p 8040:8040 -v D:\MicroValid:/app -v microvalid-m2:/root/.m2 -w /app maven:3.6.3-jdk-8 mvn -DskipTests spring-boot:run >> "%LOG%" 2>&1
echo Building and starting MicroValid. First run downloads dependencies and can take 5-10 minutes...
set /a N=0
:wait
timeout /t 15 /nobreak > nul
set /a N+=1
docker logs microvalid 2>&1 | findstr /c:"Started " > nul && goto ok
docker logs microvalid 2>&1 | findstr /c:"BUILD FAILURE" > nul && goto fail
if %N% GEQ 60 goto fail
goto wait
:ok
echo ===== STARTED ===== >> "%LOG%"
goto end
:fail
echo ===== FAILED OR TIMEOUT ===== >> "%LOG%"
:end
docker logs --tail 80 microvalid >> "%LOG%" 2>&1
echo Finished. The log is in %LOG%
pause
