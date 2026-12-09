param(
    [string]$ModsDir = "$env:APPDATA\PrismLauncher\instances\Fabulously.Optimized-v15.0.0-beta.5\minecraft\mods",
    [string]$LibsDir = "$env:APPDATA\PrismLauncher\libraries",
    [string]$OutJar  = "$PSScriptRoot\build\umbra-2.2.0+mc26.3.jar"
)

$ErrorActionPreference = "Stop"

$javac = "C:\Program Files\Zulu\zulu-25\bin\javac.exe"
$jar   = "C:\Program Files\Zulu\zulu-25\bin\jar.exe"
if (-not (Test-Path $javac)) { $javac = "javac.exe" }
if (-not (Test-Path $jar))   { $jar   = "jar.exe" }

$classesDir = Join-Path $PSScriptRoot "build\classes"
if (Test-Path $classesDir) { Remove-Item $classesDir -Recurse -Force }
New-Item -ItemType Directory -Path $classesDir -Force | Out-Null

$mcJar = Get-ChildItem $LibsDir -Recurse -Filter "minecraft-26.3-client.jar" | Select-Object -First 1 -ExpandProperty FullName
if (-not $mcJar) { throw "Could not find minecraft-26.3-client.jar under $LibsDir" }

$libJars = Get-ChildItem $LibsDir -Recurse -Filter "*.jar" |
    Where-Object { $_.FullName -ne $mcJar } |
    Select-Object -ExpandProperty FullName

$modJars = @()
if (Test-Path $ModsDir) {
    $modJars = Get-ChildItem $ModsDir -Filter "*.jar" | Select-Object -ExpandProperty FullName
}

$jijDir = Join-Path $PSScriptRoot "build\jij-jars"
$irisJar = $modJars | Where-Object { $_ -match "iris-fabric-.*\.jar$" } | Select-Object -First 1
if ($irisJar -and -not (Test-Path $jijDir)) {
    New-Item -ItemType Directory -Path $jijDir -Force | Out-Null
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead($irisJar)
    try {
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -like "META-INF/jars/*.jar") {
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, (Join-Path $jijDir $entry.Name), $true)
            }
        }
    } finally { $zip.Dispose() }
}
$jijJars = if (Test-Path $jijDir) { Get-ChildItem $jijDir -Filter "*.jar" | Select-Object -ExpandProperty FullName } else { @() }

$cp = ((@($mcJar) + $libJars + $modJars + $jijJars) | ForEach-Object { $_.Replace('\', '/') }) -join ";"
$sources = Get-ChildItem "$PSScriptRoot\src\main\java" -Recurse -Filter "*.java" | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' }

Write-Host "Compiling $($sources.Count) Java sources..."
$argFile = Join-Path $PSScriptRoot "build\javac.args"
@("-d", ('"' + $classesDir.Replace('\', '/') + '"'), "--release", "25", "-cp", ('"' + $cp + '"')) + $sources | Set-Content -Path $argFile -Encoding ASCII
& $javac "@$argFile"
if ($LASTEXITCODE -ne 0) { throw "javac failed with exit code $LASTEXITCODE" }

Copy-Item "$PSScriptRoot\src\main\resources\*" $classesDir -Recurse -Force

New-Item -ItemType Directory -Path (Split-Path $OutJar) -Force | Out-Null
& $jar --create --file $OutJar -C $classesDir .
if ($LASTEXITCODE -ne 0) { throw "jar failed with exit code $LASTEXITCODE" }

Write-Host "Built $OutJar"
