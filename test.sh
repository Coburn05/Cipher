#!/bin/sh
# Compiles the code and tests, then runs JUnit. Any arguments are passed on to JUnit.
set -e
cd "$(dirname "$0")"
junit=lib/junit-platform-console-standalone-1.11.4.jar

rm -rf build/test
javac -d build/test -cp "$junit" src/*.java test/*.java
exec java -jar "$junit" execute --class-path build/test --scan-class-path "$@"
