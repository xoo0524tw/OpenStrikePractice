param([switch]$Check, [string]$JavaHome = $env:JAVA_HOME)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
if (-not $JavaHome) {
    $javaExe = (Get-Command java.exe -ErrorAction Stop).Source
} else {
    $javaExe = Join-Path $JavaHome 'bin/java.exe'
}
$version = '1.28.0'
$expectedHash = '32342e7c1b4600f80df3471da46aee8012d3e1445d5ea1be1fb71289b07cc735'
$cache = Join-Path $projectRoot 'target/format-tools'
$formatter = Join-Path $cache "google-java-format-$version-all-deps.jar"
if (-not (Test-Path -LiteralPath $formatter)) {
    New-Item -ItemType Directory -Path $cache -Force | Out-Null
    $existing = Join-Path $projectRoot "tools/google-java-format-$version-all-deps.jar"
    if (Test-Path -LiteralPath $existing) {
        Copy-Item -LiteralPath $existing -Destination $formatter
    } else {
        Invoke-WebRequest -Uri "https://github.com/google/google-java-format/releases/download/v$version/google-java-format-$version-all-deps.jar" -OutFile $formatter
    }
}
if ((Get-FileHash -LiteralPath $formatter -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expectedHash) {
    throw 'google-java-format SHA-256 mismatch'
}
$options = @('--aosp', '--skip-reflowing-long-strings')
if ($Check) {
    $options += @('--dry-run', '--set-exit-if-changed')
} else {
    $options += '--replace'
}
$sourceRoots = @((Join-Path $projectRoot 'src/main/java'), $PSScriptRoot)
$files = @(Get-ChildItem -LiteralPath $sourceRoots -Recurse -Filter '*.java' -File | Sort-Object FullName)
# Bound command length and memory use without changing formatting between batches.
for ($offset = 0; $offset -lt $files.Count; $offset += 40) {
    $last = [Math]::Min($offset + 39, $files.Count - 1)
    $batch = @($files[$offset..$last] | ForEach-Object FullName)
    & $javaExe -jar $formatter @options @batch
    if ($LASTEXITCODE -ne 0) { throw "Java formatting failed (exit $LASTEXITCODE)." }
}
Write-Output "Java formatting verified: $($files.Count) files; AOSP, 4 spaces, google-java-format $version."
