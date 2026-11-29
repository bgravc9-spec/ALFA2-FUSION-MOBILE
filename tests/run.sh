#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
javac -d "$tmp" app/src/main/java/com/hunter/mapmobile/{Brain,Grid,VisionMath}.java tests/BrainTest.java
java -cp "$tmp" BrainTest
