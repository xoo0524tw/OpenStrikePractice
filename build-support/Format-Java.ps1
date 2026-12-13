param([switch]$Check, [switch]$Reflow, [string]$JavaHome = $env:JAVA_HOME)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$sourceRoots = @(
    Join-Path $projectRoot 'src'
    Join-Path $projectRoot 'modern/src'
    Get-ChildItem -Path (Join-Path $projectRoot 'nms/*/src') -Directory | Select-Object -ExpandProperty FullName
    $PSScriptRoot
)
$files = @(Get-ChildItem -LiteralPath $sourceRoots -Recurse -Filter '*.java' -File | Sort-Object FullName)

# Preserve manual wrapping and continuation indentation unless reflow is explicitly requested.
if (-not $Reflow) {
    $utf8 = [Text.UTF8Encoding]::new($false, $true)
    $changes = 0
    foreach ($file in $files) {
        $source = $utf8.GetString([IO.File]::ReadAllBytes($file.FullName))
        $formatted = $source.TrimStart([char]0xfeff) -replace '\r\n?', "`n"
        $formatted = $formatted -replace '(?m)[ \t]+$', ''
        $formatted = $formatted.TrimEnd([char]10) + "`n"
        if (-not [string]::Equals($source, $formatted, [StringComparison]::Ordinal)) {
            $changes++
            if ($Check) {
                Write-Output $file.FullName
            } else {
                [IO.File]::WriteAllText($file.FullName, $formatted, $utf8)
            }
        }
    }
    if ($Check -and $changes) { throw "$changes Java files need whitespace cleanup." }
    Write-Output "Java whitespace checked: $($files.Count) files, $changes changed."
    return
}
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
# Bound command length and memory use without changing formatting between batches.
for ($offset = 0; $offset -lt $files.Count; $offset += 40) {
    $last = [Math]::Min($offset + 39, $files.Count - 1)
    $batch = @($files[$offset..$last] | ForEach-Object FullName)
    & $javaExe -jar $formatter @options @batch
    if ($LASTEXITCODE -ne 0) { throw "Java formatting failed (exit $LASTEXITCODE)." }
}
Write-Output "Java formatting verified: $($files.Count) files; AOSP, 4 spaces, google-java-format $version."
