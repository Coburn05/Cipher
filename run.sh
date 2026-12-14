#!/bin/sh
# Compiles the project and starts the encrypt/decrypt prompt.
set -e
cd "$(dirname "$0")"
javac -d build src/*.java
exec java -cp build src.Main
