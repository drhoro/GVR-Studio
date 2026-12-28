#!/bin/sh
SCRIPT_DIR="$0"
if [ -L "$SCRIPT_DIR"]; then
  SCRIPT_DIR=$(readlink "$SCRIPT_DIR")
fi
cd $(dirname "$SCRIPT_DIR")
exec java -cp gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain "$@"