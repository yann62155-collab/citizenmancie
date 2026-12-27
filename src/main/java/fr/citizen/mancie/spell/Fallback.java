package fr.citizen.mancie.spell;

import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Particules Minecraft de secours, envoyées seulement aux joueurs qui n'ont pas le mod
 * (joueurs console). Les joueurs PC voient les effets ParticleStorm du mod à la place.
 */
public final class Fallback {
    private Fallback() {}

    public static <T extends ParticleOptions> void send(ServerLevel lvl, T type, double x, double y, double z,
                                                        int count, double dx, double dy, double dz, double speed) {
        for (ServerPlayer sp : lvl.players()) {
            if (sp.connection.hasChannel(SpellVisualPayload.TYPE)) continue;
            if (sp.distanceToSqr(x, y, z) > 96 * 96) continue;
            lvl.sendParticles(sp, type, false, x, y, z, count, dx, dy, dz, speed);
        }
    }
}
