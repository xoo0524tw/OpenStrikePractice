param(
    [string]$JavaHome = $env:JAVA_HOME,
    [string]$MavenRepository = (Join-Path $env:USERPROFILE '.m2/repository'),
    [string]$Output
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
if (-not $Output) { $Output = Join-Path $projectRoot 'target/api-stubs/provided-api-stubs.jar' }
$Output = [IO.Path]::GetFullPath($Output)
if (Test-Path -LiteralPath $Output) { throw "Output already exists; choose another -Output: $Output" }
$javaExe = if ($JavaHome) { Join-Path $JavaHome 'bin/java.exe' } else { (Get-Command java.exe -ErrorAction Stop).Source }
$asmVersion = '9.10.1'
$asmJars = @('asm', 'asm-tree', 'asm-commons') | ForEach-Object {
    $jar = Join-Path $MavenRepository "org/ow2/asm/$_/$asmVersion/$_-$asmVersion.jar"
    if (-not (Test-Path -LiteralPath $jar)) { throw "Missing build-tool dependency: $jar" }
    $jar
}
$inputs = @(
    'org/spigotmc/spigot-api/1.8.8-R0.1-SNAPSHOT/spigot-api-1.8.8-R0.1-SNAPSHOT.jar',
    'io/papermc/paper/paper-api/1.21.4-R0.1-SNAPSHOT/paper-api-1.21.4-R0.1-SNAPSHOT.jar',
    'org/spigotmc/spigot/1.8.8-R0.1-SNAPSHOT/spigot-1.8.8-R0.1-SNAPSHOT.jar',
    'org/spigotmc/spigot/1.12.2-R0.1-SNAPSHOT/spigot-1.12.2-R0.1-SNAPSHOT.jar',
    'org/spigotmc/spigot/1.13.2-R0.1-SNAPSHOT/spigot-1.13.2-R0.1-SNAPSHOT.jar',
    'org/spigotmc/spigot/1.14.4-R0.1-SNAPSHOT/spigot-1.14.4-R0.1-SNAPSHOT.jar',
    'org/spigotmc/spigot/1.15.2-R0.1-SNAPSHOT/spigot-1.15.2-R0.1-SNAPSHOT.jar',
    'org/spigotmc/spigot/1.16.5-R0.1-SNAPSHOT/spigot-1.16.5-R0.1-SNAPSHOT.jar'
)
$manifest = @($inputs | ForEach-Object {
    $path = Join-Path $MavenRepository $_
    if (-not (Test-Path -LiteralPath $path)) { throw "Required server API input is missing: $path" }
    [ordered]@{ artifactPath = $_; sha256 = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash.ToLowerInvariant() }
})
$recordedInputs = Join-Path $PSScriptRoot 'api-stubs-inputs.json'
if (Test-Path -LiteralPath $recordedInputs) {
    $recorded = Get-Content -LiteralPath $recordedInputs -Raw | ConvertFrom-Json
    foreach ($inputItem in $manifest) {
        $expected = @($recorded.inputs | Where-Object artifactPath -EQ $inputItem.artifactPath)
        if ($expected.Count -ne 1 -or $expected[0].sha256 -ne $inputItem.sha256) {
            throw "Server API input differs from the recorded bridge: $($inputItem.artifactPath)"
        }
    }
}
New-Item -ItemType Directory -Path (Split-Path -Parent $Output) -Force | Out-Null
& $javaExe "-Dmaven.repo.local=$MavenRepository" --class-path ($asmJars -join [IO.Path]::PathSeparator) (Join-Path $PSScriptRoot 'BuildApiStubs.java') $Output
if ($LASTEXITCODE -ne 0) { throw "API bridge generation failed (exit $LASTEXITCODE)." }
[ordered]@{
    asmVersion = $asmVersion
    inputs = $manifest
    outputSha256 = (Get-FileHash -LiteralPath $Output -Algorithm SHA256).Hash.ToLowerInvariant()
} | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath "$Output.inputs.json" -Encoding utf8
Write-Output "Generated compile-only API bridge: $Output"
