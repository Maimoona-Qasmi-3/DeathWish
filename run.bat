@echo off
if not exist out mkdir out
javac --release 21 -d out src\deathwish\*.java
if errorlevel 1 pause
java -cp out deathwish.Main
