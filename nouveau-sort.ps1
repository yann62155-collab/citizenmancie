# Cree le dossier d'un nouveau sort a partir du modele de outils\modele-sort.
param([string]$Nom, [string]$Mancie)
$ErrorActionPreference = 'Stop'
$sorts = "$PSScriptRoot\src\main\java\fr\citizen\mancie\sorts"
$utf8 = New-Object Text.UTF8Encoding $false
$mancies = 'pyromancie', 'luminomancie', 'hematomancie', 'furie_nocturne', 'dragon_blanc', 'dragon_noir'

if (-not $Nom) { $Nom = Read-Host 'Nom du sort' }
$Nom = $Nom.Trim()
if (-not $Mancie) {
    for ($i = 0; $i -lt $mancies.Count; $i++) { Write-Host ("  {0}. {1}" -f ($i + 1), $mancies[$i]) }
    $Mancie = Read-Host 'Mancie (numero ou nom)'
}
if ($Mancie -match '^[1-6]$') { $Mancie = $mancies[[int]$Mancie - 1] }
$Mancie = $Mancie.Trim().ToLower()
if ($mancies -notcontains $Mancie) { Write-Host "Mancie inconnue : $Mancie"; exit 1 }

# "Eclat d'Ete" devient eclat_d_ete, puis EclatDEte.
$simple = $Nom.Replace([string][char]0x0153, 'oe').Replace([string][char]0x0152, 'oe').Replace([string][char]0xE6, 'ae').Normalize([Text.NormalizationForm]::FormD)
$id = ([regex]::Replace($simple, '\p{Mn}', '').ToLower() -replace '[^a-z0-9]+', '_').Trim('_')
if ($id -notmatch '^[a-z]') { Write-Host 'Le nom doit commencer par une lettre.'; exit 1 }
$classe = -join ($id.Split('_') | ForEach-Object { $_.Substring(0, 1).ToUpper() + $_.Substring(1) })
$fichiers = @(Get-ChildItem $sorts -Recurse -Filter *.java)
if ($fichiers | Where-Object { [IO.File]::ReadAllText($_.FullName) -match ('(?m)^\s*id = "' + $id + '"') }) { Write-Host "Un sort s'appelle deja $id."; exit 1 }
$dossier = "$sorts\$Mancie\$id"
if (Test-Path $dossier) { Write-Host "Ce dossier existe deja : $dossier"; exit 1 }

$ordre = 1
if (Test-Path "$sorts\$Mancie") {
    Get-ChildItem "$sorts\$Mancie" -Recurse -Filter *.java | ForEach-Object {
        $m = [regex]::Match([IO.File]::ReadAllText($_.FullName), '(?m)^\s*ordre = (\d+)')
        if ($m.Success) { $ordre = [Math]::Max($ordre, [int]$m.Groups[1].Value + 1) }
    }
}

New-Item -ItemType Directory -Force $dossier | Out-Null
foreach ($f in @(@('Sort.txt', "$classe.java"), @('Fx.txt', "${classe}Fx.java"))) {
    $t = [IO.File]::ReadAllText("$PSScriptRoot\outils\modele-sort\$($f[0])", $utf8)
    $t = $t.Replace('__PAQUET__', "fr.citizen.mancie.sorts.$Mancie.$id").Replace('__MANCIE__', $Mancie.ToUpper()).Replace('__ID__', $id)
    $t = $t.Replace('__CLASSE__', $classe).Replace('__ORDRE__', "$ordre").Replace('__NOM__', $Nom.Replace('\', '\\').Replace('"', '\"'))
    [IO.File]::WriteAllText("$dossier\$($f[1])", $t, $utf8)
}
Write-Host "Cree : $dossier"
Write-Host "Ouvre $classe.java et ${classe}Fx.java, puis lance compiler.bat."
Write-Host "En jeu : /mancie donner <joueur> $id"
