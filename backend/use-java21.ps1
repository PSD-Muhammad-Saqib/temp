# powershell -ExecutionPolicy Bypass -File .\use-java21.ps1
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$javaHome = Join-Path $projectRoot '.tools\jdk-21'

if (-not (Test-Path -LiteralPath $javaHome)) {
    throw "Project-local JDK not found at $javaHome"
}

$env:JAVA_HOME = $javaHome
$env:PATH = "$javaHome\bin;$env:PATH"

Write-Host "JAVA_HOME set to $env:JAVA_HOME"
& "$javaHome\bin\java.exe" -version
