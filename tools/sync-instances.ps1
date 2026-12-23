# Sync precompiled Moid-Client jars into Prism Launcher instances.
#
# Usage:
#   powershell -File tools\sync-instances.ps1           # copy latest built jars
#   powershell -File tools\sync-instances.ps1 -Build    # gradle build all nodes first
#
# For every Prism instance that either contains a Moid-Client jar in
# minecraft/mods or is named "Moidclient*", this copies the matching
# Moid-Client-v<mod_version>+<node>.jar from versions/<node>/build/libs.
# The node is derived from the instance's actual Minecraft version
# (mmc-pack.json -> "26.4.1" -> node "26.4"), not from the instance name.
# Stale Moid-Client jars and *.jar.old backups are removed first, so a
# version swap can never end up as a duplicate-mod crash.
#
# PS 5.1 compatible.

param(
    [switch]$Build,
    [string]$InstancesRoot = "$env:APPDATA\PrismLauncher\instances"
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path $PSScriptRoot -Parent

function Resolve-MinecraftVersion([string]$instanceDir, [string[]]$existingJars) {
    # 1. mmc-pack.json (authoritative) - Prism writes "uid", some tools write "id"
    $pack = Join-Path $instanceDir 'mmc-pack.json'
    if (Test-Path $pack) {
        try {
            $json = Get-Content $pack -Raw | ConvertFrom-Json
            $comp = $json.components | Where-Object { $_.uid -eq 'net.minecraft' -or $_.id -eq 'net.minecraft' }
            if ($comp -and $comp.version) { return [string]$comp.version }
        } catch { }
    }
    # 2. suffix of an existing moid jar: Moid-Client-v1.4.0+26.2.jar -> 26.2
    foreach ($j in $existingJars) {
        if ($j -match '\+(\d+\.\d+(?:\.\d+)?)\.jar$') { return $Matches[1] }
    }
    # 3. instance name: "Moidclient 26.1.1" -> 26.1.1
    $name = Split-Path $instanceDir -Leaf
    if ($name -match '(\d+\.\d+(?:\.\d+)?)') { return $Matches[1] }
    return $null
}

function Get-Node([string]$mcVersion) {
    # "26.4.1" -> "26.4" (one jar covers the whole minor line)
    $p = $mcVersion -split '\.'
    if ($p.Count -ge 2) { return "$($p[0]).$($p[1])" }
    return $mcVersion
}

# --- optional: build all version nodes -------------------------------------
$nodes = Get-ChildItem (Join-Path $repoRoot 'versions') -Directory |
    Where-Object { Test-Path (Join-Path $_.FullName 'gradle.properties') } |
    ForEach-Object { $_.Name } | Sort-Object

if ($Build) {
    Write-Host "Building nodes: $($nodes -join ', ') ..."
    $tasks = $nodes | ForEach-Object { ":$_`:build" }
    & (Join-Path $repoRoot 'gradlew.bat') @tasks --console=plain
    if ($LASTEXITCODE -ne 0) { Write-Error "gradle build failed (exit $LASTEXITCODE)"; exit 1 }
}

# --- mod version ------------------------------------------------------------
$modVersion = $null
$props = Get-Content (Join-Path $repoRoot 'gradle.properties')
foreach ($line in $props) {
    if ($line -match '^\s*mod_version\s*=\s*(\S+)') { $modVersion = $Matches[1]; break }
}
if (-not $modVersion) { Write-Error 'mod_version not found in gradle.properties'; exit 1 }
Write-Host "mod_version=$modVersion  nodes=$($nodes -join ',')"

# --- iterate instances ------------------------------------------------------
if (-not (Test-Path $InstancesRoot)) { Write-Error "instances root not found: $InstancesRoot"; exit 1 }

$updated = 0; $current = 0; $installed = 0; $skipped = 0; $failed = 0
$srcCache = @{}

foreach ($inst in (Get-ChildItem $InstancesRoot -Directory)) {
    $modsDir = Join-Path $inst.FullName 'minecraft\mods'
    $existing = @()
    if (Test-Path $modsDir) {
        $existing = @(Get-ChildItem $modsDir -Filter 'Moid-Client-*.jar' -ErrorAction SilentlyContinue | ForEach-Object Name)
    }
    $isTarget = ($existing.Count -gt 0) -or ($inst.Name -like 'moidclient*')
    if (-not $isTarget) { continue }

    $mc = Resolve-MinecraftVersion $inst.FullName $existing
    if (-not $mc) { Write-Host "[skip ] $($inst.Name): cannot determine Minecraft version"; $skipped++; continue }
    $node = Get-Node $mc

    $src = Join-Path $repoRoot "versions\$node\build\libs\Moid-Client-v$modVersion+$node.jar"
    if (-not (Test-Path $src)) {
        # fall back to whatever version is built for that node
        $alt = @(Get-ChildItem (Join-Path $repoRoot "versions\$node\build\libs") -Filter "Moid-Client-v*+$node.jar" -ErrorAction SilentlyContinue |
            Where-Object { $_.Name -notlike '*sources*' })
        if ($alt.Count -gt 0) { $src = $alt[0].FullName }
        else {
            Write-Host "[warn ] $($inst.Name): no built jar for node $node (run with -Build)"; $skipped++; continue
        }
    }
    if (-not $srcCache.ContainsKey($src)) { $srcCache[$src] = (Get-FileHash $src -Algorithm SHA256).Hash }
    $srcHash = $srcCache[$src]
    $srcName = Split-Path $src -Leaf

    try {
        if (-not (Test-Path $modsDir)) { New-Item -ItemType Directory -Path $modsDir -Force | Out-Null }

        if ($existing.Count -eq 1 -and $existing[0] -eq $srcName) {
            $cur = Get-FileHash (Join-Path $modsDir $srcName) -Algorithm SHA256
            if ($cur.Hash -eq $srcHash) { Write-Host "[ok  ] $($inst.Name): up-to-date ($srcName, MC $mc)"; $current++; continue }
        }

        # remove every old moid jar + backups (prevents duplicate-mod crashes)
        $removed = @()
        Get-ChildItem $modsDir -Filter 'Moid-Client-*' -ErrorAction SilentlyContinue | ForEach-Object {
            $removed += $_.Name; Remove-Item $_.FullName -Force
        }
        Copy-Item $src (Join-Path $modsDir $srcName)

        $action = if ($existing.Count -gt 0) { 'update' } else { 'install' }
        $old = if ($removed.Count -gt 0) { $removed -join ', ' } else { 'none' }
        Write-Host ("[{0,-6}] {1}: MC {2} -> {3}  (removed: {4})" -f $action, $inst.Name, $mc, $srcName, $old)
        if ($action -eq 'update') { $updated++ } else { $installed++ }
    } catch {
        Write-Host "[FAIL ] $($inst.Name): $($_.Exception.Message)"; $failed++
    }
}

Write-Host ''
Write-Host "done: $updated updated, $installed installed, $current up-to-date, $skipped skipped, $failed failed"
if ($failed -gt 0) { exit 1 }
