package fr.citizen.mancie.spell;

import java.util.ArrayList;
import java.util.List;

/**
 * Tous les sorts du mod. L'identifiant (id) est celui utilisé dans les commandes
 * et dans la sauvegarde du joueur : ne pas le renommer une fois en jeu.
 */
public enum Spell {
    // --- Pyromancie ---
    TRAIT_DE_FEU("trait_de_feu", Mancie.PYROMANCIE, "Trait de feu",
            "Jet de flammes à 20 blocs : 5 dégâts et brûlure 5 s.", 60, 0, 10),
    EMBRASEMENT("embrasement", Mancie.PYROMANCIE, "Embrasement",
            "Enflamme toutes les créatures à 5 blocs autour de toi.", 300, 0, 25),
    PEAU_DE_BRAISE("peau_de_braise", Mancie.PYROMANCIE, "Peau de braise",
            "Résistance au feu pendant 45 s.", 900, 0, 20),

    // --- Luminomancie ---
    LUMIERE_GUERISSEUSE("lumiere_guerisseuse", Mancie.LUMINOMANCIE, "Lumière guérisseuse",
            "Te soigne de 3 cœurs et les joueurs proches de 2 cœurs.", 400, 0, 25),
    EBLOUISSEMENT("eblouissement", Mancie.LUMINOMANCIE, "Éblouissement",
            "Aveugle les créatures à 6 blocs pendant 5 s.", 400, 0, 20),
    REVELATION("revelation", Mancie.LUMINOMANCIE, "Révélation",
            "Fait briller les créatures à 24 blocs et te donne la vision nocturne.", 600, 0, 15),

    // --- Hématomancie ---
    DRAIN_DE_SANG("drain_de_sang", Mancie.HEMATOMANCIE, "Drain de sang",
            "Vole 2 cœurs à la cible visée (12 blocs).", 160, 0, 15),
    LAME_DE_SANG("lame_de_sang", Mancie.HEMATOMANCIE, "Lame de sang",
            "Coûte 1,5 cœur : lame sanglante de 8 dégâts (16 blocs).", 100, 3, 10),
    PACTE_DE_SANG("pacte_de_sang", Mancie.HEMATOMANCIE, "Pacte de sang",
            "Coûte 3 cœurs : Force II et Vitesse pendant 20 s.", 1200, 6, 30),

    // --- Furie Nocturne : mancie offensive de plasma, plus puissante la nuit (+25 %)
    TIR_PLASMA("tir_plasma", Mancie.FURIE_NOCTURNE, "Tir de plasma",
            "Boule de plasma (32 blocs) : 7 dégâts à la cible, 3 dégâts et recul à 3 blocs autour.", 80, 0, 30),
    PIQUE_NOCTURNE("pique_nocturne", Mancie.FURIE_NOCTURNE, "Piqué nocturne",
            "Fonce invisible sur 10 blocs puis frappe à l'arrivée : 6 dégâts, recul et ralentissement à 4 blocs.", 400, 0, 45),
    SALVE_PLASMA("salve_plasma", Mancie.FURIE_NOCTURNE, "Salve de plasma",
            "Trois tirs de plasma d'affilée sur la zone visée : 4 dégâts chacun à 3 blocs.", 600, 0, 60),

    // --- Sorts héréditaires : sorts ultimes, donnés un par un par le staff (jamais par /mancie ecole)
    LUNE_DE_SANG("lune_de_sang", Mancie.HEMATOMANCIE, "Lune de sang",
            "Héréditaire. Coûte 2 cœurs : un pentagramme géant se trace sous toi, une lune rouge apparaît au-dessus et des piques de sang jaillissent : 10 dégâts près de toi, 5 jusqu'à 7 blocs, flétrissement, et tu récupères une part du sang versé.", 1800, 4, 70),
    COMETE_DE_FEU("comete_de_feu", Mancie.PYROMANCIE, "Comète de feu",
            "Héréditaire. Le feu t'entoure puis une comète tombe du ciel sur la zone visée (30 blocs) : 12 dégâts au centre, 6 à 6 blocs, brûlure 6 s et recul.", 1800, 0, 80),
    LASER_DIVIN("laser_divin", Mancie.LUMINOMANCIE, "Laser divin",
            "Héréditaire. Une cathédrale de lumière se matérialise, puis un rayon sacré pendant 3 s, qui suit ton regard (24 blocs) : 2 dégâts toutes les 0,25 s, double contre les morts-vivants.", 1800, 0, 75),

    // --- Mancie du Dragon Blanc (Primodiau Dragonnier) : pouvoirs du dragon de glace primordial
    SOUFFLE_DRAGON_BLANC("souffle_dragon_blanc", Mancie.DRAGON_BLANC, "Souffle du Dragon Blanc",
            "Cône de glace et de flammes bleues (12 blocs) : 6 dégâts, gel et brûlure.", 200, 0, 40),
    RUGISSEMENT_DRAGON_BLANC("rugissement_dragon_blanc", Mancie.DRAGON_BLANC, "Rugissement du Dragon Blanc",
            "Repousse et ralentit fortement tout ce qui est à 8 blocs.", 500, 0, 60),
    AILES_DRAGON_BLANC("ailes_dragon_blanc", Mancie.DRAGON_BLANC, "Ailes du Dragon Blanc",
            "Battement d'ailes : t'élance dans les airs, chute lente, souffle givrant autour.", 600, 0, 50),

    // --- Mancie du Dragon Noir (Primodiau Chasseur) : pouvoirs du dragon de foudre primordial
    SOUFFLE_DRAGON_NOIR("souffle_dragon_noir", Mancie.DRAGON_NOIR, "Souffle du Dragon Noir",
            "Cône de foudre et de flammes rouges (12 blocs) : 6 dégâts, brûlure, éclair sur la cible.", 200, 0, 40),
    RUGISSEMENT_DRAGON_NOIR("rugissement_dragon_noir", Mancie.DRAGON_NOIR, "Rugissement du Dragon Noir",
            "Repousse, plonge dans les ténèbres et affaiblit tout ce qui est à 8 blocs.", 500, 0, 60),
    AILES_DRAGON_NOIR("ailes_dragon_noir", Mancie.DRAGON_NOIR, "Ailes du Dragon Noir",
            "Battement d'ailes : t'élance dans les airs, chute lente, éclairs autour.", 600, 0, 50);

    private final String id;
    private final Mancie mancie;
    private final String displayName;
    private final String description;
    private final int cooldownTicks;
    private final float healthCost;
    private final int manaCost;

    Spell(String id, Mancie mancie, String displayName, String description, int cooldownTicks, float healthCost, int manaCost) {
        this.id = id;
        this.mancie = mancie;
        this.displayName = displayName;
        this.description = description;
        this.cooldownTicks = cooldownTicks;
        this.healthCost = healthCost;
        this.manaCost = manaCost;
    }

    public String id() { return id; }
    public Mancie mancie() { return mancie; }
    public String displayName() { return displayName; }
    public String description() { return description; }
    public int cooldownTicks() { return cooldownTicks; }
    public float healthCost() { return healthCost; }
    public int manaCost() { return manaCost; }

    /** Sort héréditaire : ultime, donné uniquement à la main par le staff. */
    public boolean hereditary() {
        return this == LUNE_DE_SANG || this == COMETE_DE_FEU || this == LASER_DIVIN;
    }

    public static Spell byId(String id) {
        if (id == null) return null;
        for (Spell s : values()) if (s.id.equals(id)) return s;
        return null;
    }

    public static List<Spell> ofMancie(Mancie m) {
        List<Spell> list = new ArrayList<>();
        for (Spell s : values()) if (s.mancie == m) list.add(s);
        return list;
    }
}
