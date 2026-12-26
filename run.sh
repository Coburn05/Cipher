#!/bin/sh
# Compiles the project and starts the encrypt/decrypt prompt.
# Usage: ./run.sh <secrets file>
set -e
dir="$(cd "$(dirname "$0")" && pwd)"
javac -d "$dir/build" "$dir"/src/*.java
exec java -cp "$dir/build" src.Main "$@"
