<#
.SYNOPSIS
Build Zeus Icons from source. An unsigned APK is produced unless a signing keystore is explicitly provided.
.EXAMPLE
.\build.ps1 -SdkRoot C:\Android\sdk -XposedApiJar C:\deps\xposed-api-82.jar
#>
param(
  [string]$SdkRoot = $env:ANDROID_SDK_ROOT,
  [string]$BuildToolsDir,
  [string]$PlatformJar,
  [string]$XposedApiJar = $env:XPOSED_API_JAR,
  [string]$JavaHome = $env:JAVA_HOME,
  [string]$Keystore = $env:ZEUS_KEYSTORE,
  [string]$KeyAlias,
  [switch]$TestsOnly
)
$ErrorActionPreference='Stop'
function Checked($executable) {
  & $executable @args
  if ($LASTEXITCODE -ne 0) { throw "Tool failed ($LASTEXITCODE): $([IO.Path]::GetFileName($executable))" }
}
function Need($p) {
  if(-not $p -or -not (Test-Path -LiteralPath $p)) { throw "Required path not found: $p" }
  return (Resolve-Path -LiteralPath $p).Path
}
$base=$PSScriptRoot; $src=Join-Path $base 'src'; $tests=Join-Path $base 'tests'
if(-not $JavaHome) { throw 'Set JAVA_HOME to a JDK 17 installation or pass -JavaHome.' }
$jdk=Need (Join-Path $JavaHome 'bin')
# Each run gets a clean object directory. Never delete user files or reuse compiled classes from a previous build.
$build=Join-Path (Join-Path $base 'build') (Get-Date -Format 'yyyyMMdd-HHmmss-fff')
$testOut=New-Item -ItemType Directory -Path (Join-Path $build 'test-classes') -Force
$testFiles=@(Get-ChildItem -LiteralPath $tests -Filter '*.java' -File | Sort-Object Name | ForEach-Object {$_.FullName})
$math=@('Fit','CellFit','FreeCellFit','WidgetCover','PresentedMath','OwnedTransform','LabelBounds','FolderGeometry','WidgetPin','WidgetRouteMath','FolderCloseMath','FolderPreviewPlan','FolderGridEndpoint','IconFrame','HandoffShade','ThemePalette','Scales') | ForEach-Object {Join-Path $src ($_.ToString()+'.java')}
Checked "$jdk/javac.exe" -encoding UTF-8 -source 8 -target 8 -d $testOut.FullName @math @testFiles
foreach($tf in $testFiles) {Checked "$jdk/java.exe" -ea -cp $testOut.FullName ('local.zeus.icons.'+[IO.Path]::GetFileNameWithoutExtension($tf))}
if($TestsOnly) {return}
if(-not $BuildToolsDir) {
  if(-not $SdkRoot){$SdkRoot=$env:ANDROID_HOME};if(-not $SdkRoot){throw 'Set ANDROID_SDK_ROOT or pass -BuildToolsDir and -PlatformJar.'}
  $candidates=@(Get-ChildItem (Join-Path $SdkRoot 'build-tools') -Directory | Where-Object {$_.Name -match '^\d+\.\d+\.\d+$' -and [int]($_.Name.Split('.')[0]) -ge 35} | Sort-Object {[version]$_.Name} -Descending)
  if($candidates.Count -eq 0){throw 'Install Android SDK Build Tools 35 or newer, or pass -BuildToolsDir.'};$BuildToolsDir=$candidates[0].FullName
}
$bt=Need $BuildToolsDir
if(-not $PlatformJar){$PlatformJar=Join-Path $SdkRoot 'platforms/android-35/android.jar'}
$android=Need $PlatformJar; $api=Need $XposedApiJar
$classes=(New-Item -ItemType Directory -Path (Join-Path $build 'classes')).FullName
$dex=(New-Item -ItemType Directory -Path (Join-Path $build 'dex')).FullName
$java=@(Get-ChildItem -LiteralPath $src -Filter '*.java' -File -Recurse | Sort-Object FullName | ForEach-Object {$_.FullName})
Checked "$jdk/javac.exe" -encoding UTF-8 -source 8 -target 8 -classpath "$android;$api" -d $classes @java
$outjar=Join-Path $build 'module.jar'; Checked "$jdk/jar.exe" cf $outjar -C $classes .
Checked "$jdk/java.exe" -cp "$bt/lib/d8.jar" com.android.tools.r8.D8 --min-api 30 --lib $android --classpath $api --output $dex $outjar
$resources=Join-Path $build 'res.zip'; $raw=Join-Path $build 'raw.apk'
Checked "$bt/aapt2.exe" compile --dir (Join-Path $src 'res') -o $resources
Checked "$bt/aapt2.exe" link -I $android --manifest (Join-Path $src 'AndroidManifest.xml') -A (Join-Path $src 'assets') -o $raw $resources
Checked "$jdk/jar.exe" uf $raw -C $dex classes.dex
$unsigned=Join-Path $build 'ZeusIcons-unsigned.apk'; Checked "$bt/zipalign.exe" -f 4 $raw $unsigned
if(-not $Keystore){Write-Output "Unsigned APK: $unsigned";return}
$ks=Need $Keystore
if(-not $env:ZEUS_STORE_PASSWORD){throw 'Signing requested: set ZEUS_STORE_PASSWORD in your environment; it is never printed.'}
$signArgs=@('sign','--ks',$ks,'--ks-pass','env:ZEUS_STORE_PASSWORD','--v4-signing-enabled','false')
if($KeyAlias){$signArgs+=@('--ks-key-alias',$KeyAlias)};if($env:ZEUS_KEY_PASSWORD){$signArgs+=@('--key-pass','env:ZEUS_KEY_PASSWORD')}
$signed=Join-Path $build 'ZeusIcons.apk'; $signArgs+=@('--out',$signed,$unsigned)
Checked "$jdk/java.exe" -jar "$bt/lib/apksigner.jar" @signArgs
Checked "$jdk/java.exe" -jar "$bt/lib/apksigner.jar" verify --print-certs $signed
Write-Output "Signed APK: $signed"

