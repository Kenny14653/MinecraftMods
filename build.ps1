# Builds one mod (or all of them) from this repo into dist\.
#   .\build.ps1 item-giver        build one mod
#   .\build.ps1 all               build every mod
# It compiles against the Minecraft, Fabric Loader and Fabric API files already in your .minecraft
# folder, so play Minecraft 26.2 with Fabric once first.
param(
    [Parameter(Mandatory = $true)][string]$Mod,
    [string]$MinecraftDir = "$env:APPDATA\.minecraft",
    [string]$Release = "25"
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$Mods = 'item-giver', 'effect-menu', 'netherrack-furnace', 'max-level-255', 'max-enchant'

if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    throw "javac not found. Install JDK 25 (for example Eclipse Temurin 25), then open a new PowerShell window."
}
if (-not (Test-Path "$MinecraftDir\libraries")) { throw "Can't find $MinecraftDir\libraries. Pass -MinecraftDir." }

$cp = Join-Path $PSScriptRoot 'build\classpath'
if (-not (Test-Path "$cp\.done")) {
    Write-Host "Collecting Minecraft and Fabric jars from $MinecraftDir ..."
    Remove-Item $cp -Recurse -Force -ErrorAction SilentlyContinue
    New-Item -ItemType Directory $cp -Force | Out-Null
    Get-ChildItem "$MinecraftDir\versions" -Recurse -Filter *.jar | Where-Object { $_.FullName -like '*26.2*' } |
        Copy-Item -Destination $cp -Force
    Get-ChildItem "$MinecraftDir\libraries" -Recurse -Filter *.jar | Copy-Item -Destination $cp -Force
    $api = Get-ChildItem "$MinecraftDir\mods" -Filter 'fabric-api-*.jar' | Select-Object -First 1
    if (-not $api) { throw "Fabric API isn't in $MinecraftDir\mods." }
    Copy-Item $api.FullName $cp -Force
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead($api.FullName)
    try {
        foreach ($e in $zip.Entries) {
            if ($e.FullName -like 'META-INF/jars/*.jar') {
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, (Join-Path $cp $e.Name), $true)
            }
        }
    } finally { $zip.Dispose() }
    New-Item "$cp\.done" -ItemType File -Force | Out-Null
}

function Build-Mod([string]$m) {
    Write-Host "== Building $m"
    $out = "build\$m"
    Remove-Item $out -Recurse -Force -ErrorAction SilentlyContinue
    New-Item -ItemType Directory "$out\classes" -Force | Out-Null
    New-Item -ItemType Directory dist -Force | Out-Null
    $srcs = Get-ChildItem "$m\src" -Recurse -Filter *.java | ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' }
    [System.IO.File]::WriteAllLines((Join-Path $PSScriptRoot "$out\sources.txt"), $srcs)
    & javac --release $Release -proc:none -nowarn -encoding UTF-8 -cp "$cp\*" -d "$out\classes" "@$out\sources.txt"
    if ($LASTEXITCODE -ne 0) { throw "Compiling $m failed." }
    Copy-Item "$m\resources\*" "$out\classes" -Recurse -Force
    if (Test-Path "$m\LICENSE") { Copy-Item "$m\LICENSE" "$out\classes\LICENSE_$m" -Force }
    $version = (Get-Content "$out\classes\fabric.mod.json" -Raw | ConvertFrom-Json).version
    if (Test-Path "$m\variants") {
        foreach ($v in Get-ChildItem "$m\variants" -Directory) {
            $vd = "$out\v"
            Remove-Item $vd -Recurse -Force -ErrorAction SilentlyContinue
            Copy-Item "$out\classes" $vd -Recurse
            Copy-Item "$($v.FullName)\*" $vd -Recurse -Force
            $jar = "dist\$m-$($v.Name)-$version.jar"
            & jar --create --file $jar -C $vd .
            if ($LASTEXITCODE -ne 0) { throw "Packaging $jar failed." }
            Write-Host "   $jar"
        }
    } else {
        $jar = "dist\$m-$version.jar"
        & jar --create --file $jar -C "$out\classes" .
        if ($LASTEXITCODE -ne 0) { throw "Packaging $jar failed." }
        Write-Host "   $jar"
    }
}

if ($Mod -eq 'all') { foreach ($m in $Mods) { Build-Mod $m } } else { Build-Mod $Mod.TrimEnd('\', '/') }
