# Builds the Windows installer of Degree Planner (an .msi) with jpackage, into target\installers\.
#
# Usage, from the project folder:   powershell -File packaging\build-installer.ps1 [-Version 1.2.0] [-Type msi]
#   -Version  three numbers, for example 1.2.0 (default 0.0.0)
#   -Type     msi (default) needs the WiX Toolset 3; app-image builds the application folder without an installer
# Needs JDK 17 or later (jpackage) and Maven. Used by CircleCI on version tags and on main.
param(
    [string]$Version = "0.0.0",
    [ValidateSet("msi", "exe", "app-image")]
    [string]$Type = "msi"
)
$ErrorActionPreference = "Stop"

mvn -B -q -Pinstaller package -DskipTests
if ($LASTEXITCODE -ne 0) { throw "Maven could not build the application" }
$mainJar = (Get-ChildItem target\installer-input -Filter "degree-planner-*.jar").Name

if (Test-Path target\installers) { Remove-Item -Recurse -Force target\installers }
$arguments = @(
    "--type", $Type,
    "--name", "Degree Planner",
    "--app-version", $Version,
    "--input", "target\installer-input",
    "--main-jar", $mainJar,
    "--main-class", "com.degreeplanner.Launcher",
    "--dest", "target\installers",
    "--vendor", "UM6P College of Computing",
    "--description", "Plans a university degree from its prerequisite graph"
)
if ($Type -ne "app-image") {
    # The upgrade code never changes: installing a newer version replaces the older one.
    $arguments += @("--win-menu", "--win-shortcut", "--win-dir-chooser",
                    "--win-upgrade-uuid", "97705e0d-ac4c-45cc-af5b-45310db189c5")
}
& jpackage @arguments
if ($LASTEXITCODE -ne 0) { throw "jpackage could not build the $Type" }

Get-ChildItem target\installers
