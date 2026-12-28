# Compile le mod sans Gradle. Resultat : build\libs\citizenmancie-<version>.jar
$ErrorActionPreference = 'Stop'
$ici = $PSScriptRoot
$jdk = Get-Item "$env:LOCALAPPDATA\Packages\Microsoft.4297127D64EC6_*\LocalCache\Local\runtime\java-runtime-*\windows-x64\java-runtime-*\bin\javac.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $jdk -and $env:JAVA_HOME) { $jdk = Get-Item "$env:JAVA_HOME\bin\javac.exe" -ErrorAction SilentlyContinue }
if (-not $jdk) { Write-Host 'javac introuvable : installe un JDK 21 ou plus et regle JAVA_HOME.'; exit 1 }

$jars = Get-Content "$ici\classpath.txt" | Where-Object { $_ }
$absents = @($jars | Where-Object { -not (Test-Path -LiteralPath $_) })
if ($absents) { Write-Host 'Fichiers introuvables, corrige classpath.txt :'; $absents; exit 1 }

$version = [regex]::Match([IO.File]::ReadAllText("$ici\src\main\resources\META-INF\neoforge.mods.toml"), '(?m)^\s*version\s*=\s*"([^"]+)"').Groups[1].Value
$classes = "$ici\build\classes-$version-" + (Get-Date -Format 'yyyyMMdd-HHmmss')
$jar = "$ici\build\libs\citizenmancie-$version.jar"
New-Item -ItemType Directory -Force $classes, "$ici\build\libs" | Out-Null

$lignes = @('-proc:none', '--release 21', '-g', '-parameters', '-encoding UTF-8', '-Xlint:-removal', ('-cp "' + ($jars -join ';') + '"'), ('-d "' + $classes.Replace('\', '/') + '"'))
$lignes += Get-ChildItem "$ici\src\main\java" -Recurse -Filter *.java | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' }
[IO.File]::WriteAllLines("$ici\build\javac.txt", $lignes)
[IO.File]::WriteAllText("$ici\build\manifeste.txt", "Manifest-Version: 1.0`n")

& $jdk.FullName "@$ici\build\javac.txt"
if ($LASTEXITCODE -ne 0) { Write-Host 'Erreur de compilation : rien n''a ete cree.'; exit 1 }
& (Join-Path $jdk.DirectoryName 'jar.exe') cfm $jar "$ici\build\manifeste.txt" -C $classes . -C "$ici\src\main\resources" .
if ($LASTEXITCODE -ne 0) { exit 1 }
Write-Host "OK : $jar"
