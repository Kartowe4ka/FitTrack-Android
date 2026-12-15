#!/bin/sh
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
if [ ! -f "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" ]; then
  echo "Missing official Gradle wrapper JAR. Copy one from your Android Studio project." >&2
  exit 1
fi
exec java -Xmx64m -Xms64m -Dorg.gradle.appname=gradlew -cp "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
