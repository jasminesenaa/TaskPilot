#!/bin/bash
# Builds dist/TaskPilot.app and a zip of it. Needs a Mac, JDK 17 or newer, and Maven.
# Run it from Terminal:  ./build-mac.command   (first time: chmod +x build-mac.command)
cd "$(dirname "$0")" || exit 1

fail() {
  echo
  echo "The build failed. Copy the messages above."
  read -r -p "Press Enter to close..."
  exit 1
}

command -v mvn >/dev/null 2>&1 || { echo "Maven (mvn) was not found. Install it first, for example: brew install maven"; fail; }
command -v jpackage >/dev/null 2>&1 || { echo "jpackage was not found. Install JDK 17 or newer, for example: brew install openjdk"; fail; }

mvn clean package || fail
rm -rf dist
mkdir -p target/app
cp target/taskpilot-1.0.0.jar target/app/ || fail
jpackage --type app-image --name TaskPilot --input target/app \
  --main-jar taskpilot-1.0.0.jar --main-class taskpilot.Launcher --dest dist || fail

ARCH=$(uname -m)   # arm64 = Apple Silicon, x86_64 = Intel
ditto -c -k --keepParent dist/TaskPilot.app "dist/TaskPilot-mac-$ARCH.zip" || fail

echo
echo "Done. Open dist/TaskPilot.app, or share dist/TaskPilot-mac-$ARCH.zip"
read -r -p "Press Enter to close..."
