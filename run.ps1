$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$jdk = Get-ChildItem (Join-Path $projectRoot '.tools') -Directory -Filter 'jdk-21*' |
    Select-Object -First 1
$maven = Join-Path $projectRoot '.tools\apache-maven-3.9.11\bin\mvn.cmd'

if (-not $jdk) {
    throw 'Project-local Java 21 was not found in .tools.'
}
if (-not (Test-Path $maven)) {
    throw 'Project-local Maven was not found in .tools.'
}

$env:JAVA_HOME = $jdk.FullName
$env:PATH = "$($jdk.FullName)\bin;$env:PATH"
Push-Location $projectRoot
try {
    & $maven '-Dmaven.repo.local=.m2/repository' '-B' 'javafx:run'
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
}
finally {
    Pop-Location
}
