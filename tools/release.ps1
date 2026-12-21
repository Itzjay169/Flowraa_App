# Flowraa Release Helper for Windows PowerShell (Gradle)
param (
    [ValidateSet("patch", "minor", "major", "none")]
    [string]$bump = "patch",
    [string]$notes = "",
    [switch]$skipBuild
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
$gradleFile = Join-Path $repoRoot "app\build.gradle.kts"
$releasesJsonPath = Join-Path $repoRoot "releases\releases.json"
$changelogPath = Join-Path $repoRoot "CHANGELOG.md"

$gradleContent = Get-Content -Path $gradleFile -Raw
if ($gradleContent -notmatch 'versionCode\s*=\s*(\d+)' -or $gradleContent -notmatch 'versionName\s*=\s*"([^"]+)"') {
    throw "Could not parse versionCode / versionName from $gradleFile"
}

$gradleContent -match 'versionCode\s*=\s*(\d+)' | Out-Null
$currentCode = [int]$Matches[1]
$gradleContent -match 'versionName\s*=\s*"([^"]+)"' | Out-Null
$currentVersion = $Matches[1]

$parts = $currentVersion.Split('.')
if ($parts.Length -ne 3) {
    throw "Expected semantic version X.Y.Z, got $currentVersion"
}
$major = [int]$parts[0]
$minor = [int]$parts[1]
$patch = [int]$parts[2]

switch ($bump) {
    "major" { $major++; $minor = 0; $patch = 0; $newCode = $currentCode + 1 }
    "minor" { $minor++; $patch = 0; $newCode = $currentCode + 1 }
    "patch" { $patch++; $newCode = $currentCode + 1 }
    "none"  { $newCode = $currentCode }
}

$newVersion = "$major.$minor.$patch"
$today = Get-Date -Format "yyyy-MM-dd"
Write-Host "Flowraa release: $currentVersion ($currentCode) -> $newVersion ($newCode)" -ForegroundColor Cyan

if ($bump -ne "none") {
    $updatedGradle = $gradleContent `
        -replace 'versionCode\s*=\s*\d+', "versionCode = $newCode" `
        -replace 'versionName\s*=\s*"[^"]+"', "versionName = `"$newVersion`""
    Set-Content -Path $gradleFile -Value $updatedGradle -NoNewline
}

$apkName = "Flowraa-v$newVersion.apk"
$sha256 = ""
$fileSizeMb = 0.0

if (-not $skipBuild) {
    Push-Location $repoRoot
    try {
        .\gradlew.bat assembleRelease --no-daemon --console=plain
        if ($LASTEXITCODE -ne 0) { throw "Gradle assembleRelease failed." }
    } finally {
        Pop-Location
    }

    $builtApk = Join-Path $repoRoot "app\build\outputs\apk\release\app-release.apk"
    if (-not (Test-Path $builtApk)) { throw "Expected APK not found at $builtApk" }

    $outApk = Join-Path $repoRoot "releases\$apkName"
    Copy-Item -Path $builtApk -Destination $outApk -Force
    $sha256 = (Get-FileHash -Path $outApk -Algorithm SHA256).Hash.ToLower()
    $fileSizeMb = [math]::Round(((Get-Item $outApk).Length / 1MB), 1)
    Write-Host "Built: $outApk ($fileSizeMb MB, SHA-256: $sha256)" -ForegroundColor Green
}

$noteItems = if ([string]::IsNullOrWhiteSpace($notes)) {
    @("Maintenance and stability improvements.")
} else {
    $notes.Split(';') | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne "" }
}

if (Test-Path $releasesJsonPath) {
    $existing = Get-Content -Path $releasesJsonPath -Raw | ConvertFrom-Json
    $list = @($existing)
    $entry = [ordered]@{
        line             = "native"
        version          = $newVersion
        buildNumber      = $newCode
        releaseDate      = $today
        title            = "Flowraa v$newVersion — Native Android (Kotlin)"
        apkFileName      = $apkName
        fileSizeMb       = $fileSizeMb
        sha256           = $sha256
        downloadUrl      = $apkName
        githubReleaseUrl = "https://github.com/Itzjay169/Flowraa_App"
        changes          = [ordered]@{
            Added   = @($noteItems)
            Changed = @()
            Fixed   = @()
            Removed = @()
        }
    }
    $updated = @($entry) + ($list | Where-Object { -not ($_.line -eq "native" -and $_.version -eq $newVersion) })
    $updated | ConvertTo-Json -Depth 6 | Set-Content -Path $releasesJsonPath -Encoding UTF8
}

if ($bump -ne "none" -and (Test-Path $changelogPath)) {
    $changelog = Get-Content -Path $changelogPath -Raw
    $bullets = ($noteItems | ForEach-Object { "- $_" }) -join "`n"
    $section = "## [$newVersion] - $today`n`n### Changed`n$bullets`n`n---`n`n"
    $marker = "---`n`n## ["
    if ($changelog -match "---\r?\n\r?\n## \[") {
        $changelog = [regex]::Replace($changelog, "---\r?\n\r?\n## \[", "---`n`n$section## [", 1)
        Set-Content -Path $changelogPath -Value $changelog -NoNewline
    }
}

Write-Host "Done! Review changes and create a git tag manually when ready (no tag was created)." -ForegroundColor Yellow
