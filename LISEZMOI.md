# Citizen Compétences (`citizencompetences`)

Mod NeoForge **21.1.215** (Minecraft 1.21.1, Java 21) pour le serveur RP Citizen.

## Pour les joueurs
- **Touche O** (modifiable dans Options › Commandes), `/competences`, ou la section **Compétences** du parchemin `/citizen`.
- On gagne des points en jeu selon les catégories créées par le staff (ex. *Botanique* : 10 fleurs cueillies = 1 point) et grâce aux missions.
- Les points servent à améliorer :
  - **Vie** : cœurs en plus
  - **Force** : dégâts au corps à corps
  - **Mana** : les sorts de Citizen Mancie se rechargent plus vite
  - **Endurance** : on a faim moins vite
  - **Vitesse** : déplacement plus rapide
  - **Chance** : un niveau gratuit dans une compétence tirée au hasard (par défaut Force, Endurance ou Vitesse)
- Joueurs console : `/competences` ouvre un menu Xbox (Citizen Bedrock) ; sinon une version cliquable dans le chat.

## Pour le staff : le site (port 30024)
`http://mc312.boxtoplay.com:30024` — mot de passe par défaut **2007** (à changer dans l'onglet Réglages).
Le port **30024** doit être ouvert chez BoxToPlay.

- **Catégories de gains** : créer « Botanique », « Minage »… et leurs règles
  (casser un bloc, tuer une créature, fabriquer, cuire au four, pêcher, faire naître un animal),
  avec des cibles (`minecraft:poppy`, `#minecraft:small_flowers`, `*`), la quantité et les points.
  Plafond de points par jour possible.
- **Améliorations** : coût de base, coût par niveau, niveau max, bonus par niveau, activer/désactiver ; réglages de la Chance.
- **Missions** : créer des missions avec leur récompense, les valider pour un ou plusieurs joueurs (même hors ligne).
- **Joueurs** : points, niveaux, historique ; donner/retirer des points, fixer des niveaux, remettre à zéro.

Tout est appliqué **immédiatement en jeu**, sans redémarrer le serveur.

## Commandes staff (OP niveau 2)
```
/competences admin site
/competences admin donner <joueur> <points>
/competences admin retirer <joueur> <points>
/competences admin mission <joueur> <idMission>
/competences admin niveau <joueur> <vie|force|mana|endurance|vitesse> <niveau>
/competences admin reset <joueur> [rembourser true|false]
/competences admin voir <joueur>
/competences admin recharger
```

## Fichiers
- `config/citizen/competences.json` : réglages (modifiés par le site).
- `<monde>/citizencompetences/joueurs.json` : points et niveaux des joueurs.

## Liens avec les autres mods Citizen
- **Citizen Mancie** (1.0.3 et +) : lit la compétence Mana pour réduire la recharge des sorts.
- **Citizen Hub** (1.3.2 et +) : section « Compétences » dans `/citizen`.
- **Citizen Bedrock** : menu natif pour les joueurs console (facultatif).

Anti-triche : un bloc posé par un joueur puis recassé ne rapporte rien ; seules les cultures mûres comptent ; rien en créatif.

## Interface
Le panneau des compétences reprend le style des menus Citizen (cadre royal, boutons, blason).
Polices Cinzel et Cinzel Decorative sous licence SIL Open Font License (voir `licences/`).
