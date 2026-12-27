package fr.citizen.mancie.spell;

import fr.citizen.mancie.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Niveaux des sorts : chaque niveau ajoute 10 % de puissance (dégâts, soins, durée des effets).
 * Un sort s'entraîne en touchant des joueurs ou des mobs.
 */
public final class SpellLevels {
    public static final int MAX_LEVEL = 10;
    /** Bonus de puissance par niveau au-dessus du niveau 1. */
    public static final double BONUS_PER_LEVEL = 0.10;
    /** Cibles comptées au maximum par lancer. */
    public static final int MAX_XP_PER_CAST = 5;

    private SpellLevels() {}

    /** Expérience à atteindre pour passer du niveau donné au suivant. */
    public static int xpNeeded(int level) {
        return 10 * level;
    }

    public static float power(int level) {
        return (float) (1.0 + BONUS_PER_LEVEL * (Math.max(1, level) - 1));
    }

    public static float power(ServerPlayer p, Spell s) {
        return power(p.getData(ModAttachments.DATA).level(s));
    }

    public static int bonusPercent(int level) {
        return (int) Math.round(BONUS_PER_LEVEL * 100 * (Math.max(1, level) - 1));
    }

    public static void train(ServerPlayer p, Spell s, int amount) {
        if (amount <= 0) return;
        MancieData d = p.getData(ModAttachments.DATA);
        if (!d.has(s)) return;
        int level = d.level(s);
        if (level >= MAX_LEVEL) return;
        int xp = d.xpOf(s) + Math.min(amount, MAX_XP_PER_CAST);
        boolean up = false;
        while (level < MAX_LEVEL && xp >= xpNeeded(level)) {
            xp -= xpNeeded(level);
            level++;
            up = true;
        }
        if (level >= MAX_LEVEL) xp = 0;
        p.setData(ModAttachments.DATA, d.withProgress(s, level, xp));
        if (up) announce(p, s, level);
        ModNetwork.syncSpells(p);
    }

    public static void set(ServerPlayer p, Spell s, int level) {
        MancieData d = p.getData(ModAttachments.DATA);
        int lv = Math.max(1, Math.min(MAX_LEVEL, level));
        p.setData(ModAttachments.DATA, d.withProgress(s, lv, 0));
        ModNetwork.syncSpells(p);
    }

    private static void announce(ServerPlayer p, Spell s, int level) {
        p.sendSystemMessage(Component.literal("✦ " + s.displayName() + " passe au niveau " + level
                        + (level >= MAX_LEVEL ? " (maximum)" : "") + " : +" + bonusPercent(level) + " % de puissance")
                .withColor(s.mancie().rgb()));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9f, 1.6f);
        Fallback.send(p.serverLevel(), ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.8, 0.4, 0.3);
    }
}
