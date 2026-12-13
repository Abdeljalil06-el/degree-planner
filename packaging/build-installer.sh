#!/usr/bin/env bash
# Builds the Linux installer of Degree Planner (a .deb package) with jpackage, into target/installers/.
#
# Usage, from the project folder:   packaging/build-installer.sh [version]
#   version  three numbers, for example 1.2.0 (default 0.0.0)
# Needs JDK 17 or later (jpackage), Maven, dpkg-deb and fakeroot. Used by CircleCI on version tags and on main.
set -euo pipefail

VERSION="${1:-0.0.0}"

mvn -B -q -Pinstaller package -DskipTests
MAIN_JAR="$(cd target/installer-input && ls degree-planner-*.jar)"

rm -rf target/installers
jpackage --type deb \
    --name degree-planner \
    --app-version "$VERSION" \
    --input target/installer-input \
    --main-jar "$MAIN_JAR" \
    --main-class com.degreeplanner.Launcher \
    --dest target/installers \
    --vendor "UM6P College of Computing" \
    --description "Plans a university degree from its prerequisite graph" \
    --linux-shortcut \
    --linux-menu-group Education \
    --linux-app-category education

ls -l target/installers
