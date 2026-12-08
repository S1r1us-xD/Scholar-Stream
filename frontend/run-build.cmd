@echo off
cd /d %~dp0
set CI=true
set DISABLE_ESLINT_PLUGIN=true
call npx react-scripts build > build-run.log 2>&1
echo DONE > build-run.done
