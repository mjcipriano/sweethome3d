param(
  [Parameter(Mandatory = $true)]
  [string]$Version,

  [Parameter(Mandatory = $true)]
  [string]$ArtifactDirectory,

  [switch]$SkipArchiveCheck
)

$ErrorActionPreference = "Stop"
Set-StrictMode -Version Latest

$root = Split-Path -Parent $PSScriptRoot
$artifacts = Join-Path $root $ArtifactDirectory
$jar = Join-Path $artifacts "SweetHome3D-$Version.jar"

if (-not (Test-Path $jar)) {
  throw "Missing executable JAR: $jar"
}

$requiredEntries = @(
  "META-INF/MANIFEST.MF",
  "com/eteks/sweethome3d/SweetHome3DBootstrap.class",
  "com/eteks/sweethome3d/swing/HomeMCPBridge.class",
  "com/eteks/sweethome3d/plugin/webxr/WebXRPreviewPlugin.class",
  "com/eteks/sweethome3d/plugin/webxr/ApplicationPlugin.properties",
  "com/eteks/sweethome3d/plugin/webxr/webxr-viewer.js",
  "com/eteks/sweethome3d/plugin/webxr/webxr-merge.js",
  "com/eteks/sweethome3d/plugin/webxr/webxr-game.js",
  "com/eteks/sweethome3d/plugin/webxr/webxr-game-physics.js",
  "com/eteks/sweethome3d/plugin/webxr/webxr-game.html",
  "com/eteks/sweethome3d/plugin/webxr/webxr-notes.js",
  "com/eteks/sweethome3d/plugin/webxr/webxr-notes-ui.js",
  "com/eteks/sweethome3d/plugin/webxr/webxr-use.js",
  "com/eteks/sweethome3d/plugin/webxr/webxr-game-play.js",
  "com/eteks/sweethome3d/plugin/webxr/webxr-game-avatar.js",
  "com/eteks/sweethome3d/plugin/webxr/webxr-keystore.p12",
  "java3d-1.6/j3dcore.jar",
  "java3d-1.6/vecmath.jar",
  "com/eteks/sweethome3d/io/DefaultFurnitureCatalog.properties",
  "com/eteks/sweethome3d/io/DefaultTexturesCatalog.properties"
)
$jarEntries = & jar tf $jar
foreach ($entry in $requiredEntries) {
  if ($jarEntries -notcontains $entry) {
    throw "Executable JAR is missing required entry: $entry"
  }
}
$nativeEntry = if ($IsWindows) {
  "native/windows/x64/sweethome3d_model_lod.dll"
} elseif ($IsMacOS) {
  "native/macos/x64/libsweethome3d_model_lod.dylib"
} else {
  "native/linux/x64/libsweethome3d_model_lod.so"
}
if ($jarEntries -notcontains $nativeEntry) {
  throw "Executable JAR is missing platform model LOD library: $nativeEntry"
}

$zip = [System.IO.Compression.ZipFile]::OpenRead($jar)
try {
  $manifestEntry = $zip.GetEntry("META-INF/MANIFEST.MF")
  if ($null -eq $manifestEntry) {
    throw "Executable JAR is missing META-INF/MANIFEST.MF."
  }
  $reader = [System.IO.StreamReader]::new($manifestEntry.Open())
  try {
    $manifest = $reader.ReadToEnd()
  } finally {
    $reader.Dispose()
  }
} finally {
  $zip.Dispose()
}
if ($manifest -notmatch "(?m)^Implementation-Version: $([regex]::Escape($Version))\r?$") {
  throw "Executable JAR manifest version does not match release version $Version."
}

if (-not $SkipArchiveCheck) {
  $archives = @(Get-ChildItem $artifacts -File | Where-Object {
    $_.Name -match "^SweetHome3D-$([regex]::Escape($Version))-(windows|linux|macos)-x64\.(zip|tar\.gz)$"
  })
  if ($archives.Count -ne 1) {
    throw "Expected exactly one platform archive, found $($archives.Count)."
  }
  if ($archives[0].Length -lt 50MB) {
    throw "Platform archive is unexpectedly small: $($archives[0].Length) bytes."
  }
  Write-Host "Verified $($archives[0].Name) and $(Split-Path $jar -Leaf)."
} else {
  Write-Host "Verified $(Split-Path $jar -Leaf)."
}
