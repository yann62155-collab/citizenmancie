# Citizen Mancie (citizenmancie)

Mod NeoForge **21.1.215** / Minecraft **1.21.1** / Java 21 pour le serveur RP Citizen.

## Joueurs
- **Maintenir G** : la roulette s'ouvre, vise un sort à la souris, **relâche G** pour le lancer.
- Appui bref sur G : la roulette reste ouverte → clic gauche (ou G) pour lancer, clic droit / Échap pour fermer.
- `/sorts` : voir son grimoire.
- `/sort <id>` : lancer un sort sans la roulette (joueurs console / Bedrock).
- On ne peut **jamais** apprendre un sort seul : seul le staff l'enseigne.

## Effets visuels
Tous les effets des sorts sont dessinés avec **ParticleStorm** (obligatoire, serveur et joueurs), avec les textures
du mod (halo, cœur, étoile, anneau, fumée) : aucune particule Minecraft chez les joueurs PC.
- Émetteurs réglables dans `assets/citizenmancie/particle_definitions/fx_*.json` (couleur, taille, vitesse… par variables Molang).
- Les joueurs sans le mod (console) reçoivent des particules de secours.
- L'intensité augmente avec le niveau du sort.

## Niveaux des sorts
- Chaque sort a un niveau, de 1 à 10. **Chaque niveau ajoute 10 % de puissance** : dégâts, soins et durée des effets
  (niveau 10 = +90 %).
- Un sort s'entraîne en **touchant des joueurs ou des mobs** : 1 point par cible touchée, 5 au maximum par lancer.
  Peau de braise, Pacte de sang et Lumière guérisseuse gagnent 1 point même sans cible.
- Points à atteindre pour passer au niveau suivant : 10 × niveau actuel (10, 20, 30… 90 ; 450 au total pour le niveau 10).
- Le niveau et la progression s'affichent dans la roulette, dans `/sorts` et `/mancie voir`.
- Retirer un sort efface son niveau.

## Mana
- Chaque sort coûte du mana (barre bleue en bas à gauche, et dans la roulette).
- Le mana se recharge chaque seconde : 1 + (mana max / 100) par seconde.
- Le **mana max s'améliore avec le temps** : +1 toutes les 5 minutes connecté, +0,5 par sort lancé.
- Départ à 50, **limite 150** pour un mancien.
- **Primordiaux** (Primodiau avec une mancie Dragon Blanc / Dragon Noir) : départ à 100, progression x3, **limite 500**.
  S'il perd son grade, sa progression est gardée mais son maximum retombe à 150.
- Créatif : aucun coût.
- Coûts : trait de feu 10, embrasement 25, peau de braise 20, lumière guérisseuse 25, éblouissement 20,
  révélation 15, drain 15, lame de sang 10, pacte 30, souffles 40, rugissements 60, ailes 50.

## Staff (OP niveau 2)
| Commande | Effet |
|---|---|
| `/mancie donner <joueur> <sort>` | Enseigne un sort (sauvegardé, gardé à la mort) |
| `/mancie ecole <joueur> <mancie>` | Enseigne tous les sorts d'une mancie |
| `/mancie retirer <joueur> <sort>` | Retire un sort |
| `/mancie vider <joueur>` | Retire tous les sorts |
| `/mancie voir <joueur>` | Voir le grimoire d'un joueur |
| `/mancie mana <joueur>` | Voir le mana d'un joueur |
| `/mancie mana <joueur> <max>` | Régler son mana max acquis (0 à 500, limité à 150 s'il n'est pas primordial) |
| `/mancie niveau <joueur> <sort> <niveau>` | Régler le niveau d'un sort (1 à 10) |
| `/mancie liste` | Liste de tous les sorts et leurs id |

## Sorts
| Mancie | id | Effet | Recharge |
|---|---|---|---|
| ✹ Pyromancie | `trait_de_feu` | Jet de flammes 20 blocs, 5 dégâts + brûlure 5 s | 3 s |
| | `embrasement` | Enflamme les créatures à 5 blocs | 15 s |
| | `peau_de_braise` | Résistance au feu 45 s | 45 s |
| ☀ Luminomancie | `lumiere_guerisseuse` | Soin 3 cœurs (2 aux joueurs proches) | 20 s |
| | `eblouissement` | Aveuglement 5 s à 6 blocs | 20 s |
| | `revelation` | Fait briller les créatures à 24 blocs + vision nocturne | 30 s |
| ❤ Hématomancie | `drain_de_sang` | Vole 2 cœurs à la cible (12 blocs) | 8 s |
| | `lame_de_sang` | Coûte 1,5 cœur : 8 dégâts (16 blocs) | 5 s |
| | `pacte_de_sang` | Coûte 3 cœurs : Force II + Vitesse 20 s | 60 s |

| ❄ Dragon Blanc (Primodiau Dragonnier) | `souffle_dragon_blanc` | Cône de glace + flammes bleues 12 blocs : 6 dégâts, gel, brûlure | 10 s |
| | `rugissement_dragon_blanc` | Repousse et ralentit fortement à 8 blocs | 25 s |
| | `ailes_dragon_blanc` | S'élance dans les airs, chute lente, souffle givrant | 30 s |
| ⚡ Dragon Noir (Primodiau Chasseur) | `souffle_dragon_noir` | Cône de foudre + flammes rouges 12 blocs : 6 dégâts, brûlure, éclair (+3) | 10 s |
| | `rugissement_dragon_noir` | Repousse, ténèbres et faiblesse à 8 blocs | 25 s |
| | `ailes_dragon_noir` | S'élance dans les airs, chute lente, éclairs (3 dégâts autour) | 30 s |

Les mancies primordiales demandent Citizen Factions : seul un membre de la faction avec la permission
« Monter le dragon primordial » (Primodiau par défaut) peut les apprendre et les lancer. S'il perd ce grade,
il garde les sorts dans son grimoire mais ne peut plus les lancer.

| ☾ Furie Nocturne | `tir_plasma` | Boule de plasma 32 blocs : 7 dégâts à la cible, 3 dégâts + recul à 3 blocs | 4 s |
| | `pique_nocturne` | Fonce invisible sur 10 blocs, frappe à l'arrivée : 6 dégâts, recul, ralentissement à 4 blocs | 20 s |
| | `salve_plasma` | Trois tirs de plasma d'affilée : 4 dégâts chacun à 3 blocs | 30 s |

### Sorts héréditaires
Sorts ultimes, donnés **un par un** par le staff avec `/mancie donner` (jamais par `/mancie ecole`). Liseré doré dans la roulette.

| Mancie | id | Effet | Coût | Recharge |
|---|---|---|---|---|
| ❤ Hématomancie | `lune_de_sang` | Pentagramme géant sous le lanceur, lune rouge suspendue au-dessus, piques de sang : 10 dégâts près du lanceur, 5 jusqu'à 7 blocs, flétrissement, soin d'une part du sang versé | 70 mana + 2 cœurs | 90 s |
| ✹ Pyromancie | `comete_de_feu` | Le feu entoure le lanceur, puis une comète tombe du ciel (30 blocs) : 12 dégâts au centre, 6 à 6 blocs, brûlure 6 s, recul | 80 mana | 90 s |
| ☀ Luminomancie | `laser_divin` | Une cathédrale de lumière se matérialise, puis rayon sacré 3 s qui suit le regard (24 blocs) : 2 dégâts / 0,25 s, double contre les morts-vivants | 75 mana | 90 s |

La Furie Nocturne est une mancie offensive : **+25 % de puissance la nuit**. Coûts : 30, 45 et 60 mana.

Aucun sort ne met le feu aux blocs (sécurité pour les villes en bois).
Les sorts blessent aussi les joueurs, même si le PvP est désactivé sur le serveur.
Mancies valides pour `/mancie ecole` : `pyromancie`, `luminomancie`, `hematomancie`, `furynocturne`, `dragonblanc`, `dragonnoir`.

## Compilation
Pousser sur la branche `main` du dépôt GitHub : GitHub Actions compile et publie le `.jar` dans **Releases**.
En local : `./gradlew build` → `build/libs/citizenmancie-1.0.2.jar`.

À installer sur le **serveur** et chez les **joueurs PC** (roulette). Les joueurs sans le mod peuvent quand même se connecter et utiliser `/sort`.
