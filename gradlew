#!/usr/bin/env sh
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd -P)
exec java -Xmx2048m -jar "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" "$@"
