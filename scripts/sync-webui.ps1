#!/usr/bin/env pwsh
# Builds the Compose Multiplatform wasmJs production bundle and syncs it
# (gzip-compressed, excluding unused 99MB JVM Sarasa full fonts) into
# Temp/crush/internal/webui/dist for Go `//go:embed`.
param(
    [switch]$SkipGradleBuild,
    [string]$CrushDir = "Temp/crush"
)

$ErrorActionPreference = "Stop"
$RepoRoot = Resolve-Path (Join-Path $PSScriptRoot "..")
Push-Location $RepoRoot
try {
    if (-not $SkipGradleBuild) {
        Write-Host "==> Building :composeApp:wasmJsBrowserDistribution ..."
        & .\gradlew.bat :composeApp:wasmJsBrowserDistribution --console=plain
        if ($LASTEXITCODE -ne 0) {
            throw "Gradle wasmJsBrowserDistribution failed with exit code $LASTEXITCODE"
        }
    }

    $distSrc = Join-Path $RepoRoot "composeApp/build/dist/wasmJs/productionExecutable"
    if (-not (Test-Path $distSrc)) {
        throw "Web distribution directory not found: $distSrc"
    }

    $distDst = Join-Path $RepoRoot (Join-Path $CrushDir "internal/webui/dist")
    if (Test-Path $distDst) {
        Remove-Item -Recurse -Force $distDst
    }
    New-Item -ItemType Directory -Path $distDst -Force | Out-Null

    $gzipExts = @(".wasm", ".js", ".mjs", ".ttf", ".otf", ".css", ".html", ".svg", ".json")
    $totalRaw = [long]0
    $totalEmbedded = [long]0
    $fileCount = 0

    Get-ChildItem -Path $distSrc -Recurse -File | ForEach-Object {
        $rel = $_.FullName.Substring($distSrc.Length).TrimStart("\", "/")
        $relUnix = $rel.Replace("\", "/")

        # Skip source maps and unused full 99MB Compose Resources Sarasa TTFs
        # (wasmJsMain loads the compact ~5MB gzipped subset fonts from fonts/*.ttf).
        if ($relUnix.EndsWith(".map")) { return }
        if ($relUnix -match "composeResources/.+/font/sarasa_.*\.ttf$") { return }

        $targetBase = Join-Path $distDst $rel
        $targetDir = Split-Path -Parent $targetBase
        if (-not (Test-Path $targetDir)) {
            New-Item -ItemType Directory -Path $targetDir -Force | Out-Null
        }

        $totalRaw += $_.Length
        $ext = $_.Extension.ToLowerInvariant()
        if ($gzipExts -contains $ext) {
            $gzPath = "$targetBase.gz"
            $inStream = [System.IO.File]::OpenRead($_.FullName)
            try {
                $outStream = [System.IO.File]::Create($gzPath)
                try {
                    $gzStream = New-Object System.IO.Compression.GZipStream($outStream, [System.IO.Compression.CompressionLevel]::SmallestSize)
                    try {
                        $inStream.CopyTo($gzStream)
                    } finally {
                        $gzStream.Dispose()
                    }
                } finally {
                    $outStream.Dispose()
                }
            } finally {
                $inStream.Dispose()
            }
            $totalEmbedded += (Get-Item $gzPath).Length
        } else {
            Copy-Item -Path $_.FullName -Destination $targetBase -Force
            $totalEmbedded += $_.Length
        }
        $fileCount++
    }

    Write-Host ("==> Synced {0} assets into {1}" -f $fileCount, $distDst)
    Write-Host ("    Uncompressed: {0:N2} MB -> Embedded (gzip): {1:N2} MB" -f ($totalRaw / 1MB), ($totalEmbedded / 1MB))
} finally {
    Pop-Location
}
