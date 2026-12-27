package fr.citizen.mancie.client;

import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.client.compat.ArsParticles;
import fr.citizen.mancie.client.compat.StormEmitters;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Effets visuels des sorts côté client.
 * Avec Ars Nouveau : halos et étincelles lumineuses colorées.
 * Avec ParticleStorm : émetteurs dédiés (assets/citizenmancie/particle_definitions).
 * Sans ces mods : particules Minecraft de remplacement.
 */
@EventBusSubscriber(modid = CitizenMancie.MODID, value = Dist.CLIENT)
public final class SpellFx {
    private static final List<Fx> ACTIVE = new ArrayList<>();
    private static final int MAX_ACTIVE = 24;
    private static boolean warned = false;

    private SpellFx() {}

    public static void start(SpellVisualPayload p) {
        Vec3 dir = new Vec3(p.dx(), p.dy(), p.dz());
        if (dir.lengthSqr() < 1.0E-4) dir = new Vec3(0, 0, 1);
        Fx fx = new Fx(p.spellId(), new Vec3(p.x(), p.y(), p.z()), dir.normalize(),
                new Vec3(p.ex(), p.ey(), p.ez()), p.casterId(), Math.max(1, p.level()));
        synchronized (ACTIVE) {
            ACTIVE.add(fx);
            while (ACTIVE.size() > MAX_ACTIVE) ACTIVE.remove(0);
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        synchronized (ACTIVE) {
            if (ACTIVE.isEmpty()) return;
            Iterator<Fx> it = ACTIVE.iterator();
            while (it.hasNext()) {
                Fx fx = it.next();
                try {
                    if (!fx.tick(mc.level)) it.remove();
                } catch (RuntimeException e) {
                    it.remove();
                    if (!warned) {
                        warned = true;
                        CitizenMancie.LOGGER.error("[Citizen Mancie] Effet de sort interrompu", e);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        synchronized (ACTIVE) {
            ACTIVE.clear();
        }
    }

    // =====================================================================================

    private static final class Fx {
        final String id;
        final Vec3 origin;
        final Vec3 dir;
        final Vec3 end;
        final int casterId;
        final float power;
        final Vec3 right;
        final Vec3 up;
        int age = -1;
        ClientLevel level;
        RandomSource rnd;

        Fx(String id, Vec3 origin, Vec3 dir, Vec3 end, int casterId, int spellLevel) {
            this.id = id;
            this.origin = origin;
            this.dir = dir;
            this.end = end;
            this.casterId = casterId;
            this.power = 1f + 0.1f * (spellLevel - 1);
            Vec3 r = dir.cross(new Vec3(0, 1, 0));
            if (r.lengthSqr() < 1.0E-4) r = new Vec3(1, 0, 0);
            this.right = r.normalize();
            this.up = right.cross(dir).normalize();
        }

        /** Renvoie false quand l'effet est terminé. */
        boolean tick(ClientLevel lvl) {
            age++;
            level = lvl;
            rnd = lvl.random;
            return switch (id) {
                case "trait_de_feu" -> traitDeFeu();
                case "embrasement" -> embrasement();
                case "peau_de_braise" -> peauDeBraise();
                case "lumiere_guerisseuse" -> lumiereGuerisseuse();
                case "eblouissement" -> eblouissement();
                case "revelation" -> revelation();
                case "drain_de_sang" -> drainDeSang();
                case "lame_de_sang" -> lameDeSang();
                case "pacte_de_sang" -> pacteDeSang();
                case "souffle_dragon_blanc" -> souffle(true);
                case "souffle_dragon_noir" -> souffle(false);
                case "rugissement_dragon_blanc" -> rugissement(true);
                case "rugissement_dragon_noir" -> rugissement(false);
                case "ailes_dragon_blanc" -> ailes(true);
                case "ailes_dragon_noir" -> ailes(false);
                case "tir_plasma" -> tirPlasma();
                case "pique_nocturne" -> piqueNocturne();
                case "salve_plasma" -> salvePlasma();
                case "lune_de_sang" -> luneDeSang();
                case "comete_de_feu" -> cometeDeFeu();
                case "laser_divin" -> laserDivin();
                default -> false;
            };
        }

        // ------------------------------------------------------------------ positions

        Vec3 caster() {
            Entity e = level.getEntity(casterId);
            return e != null ? e.position() : origin;
        }

        Vec3 chest() {
            return caster().add(0, 1.2, 0);
        }

        Vec3 hand() {
            Entity e = level.getEntity(casterId);
            Vec3 eye = e != null ? e.getEyePosition() : origin.add(0, 1.5, 0);
            return eye.add(dir.scale(0.6)).add(right.scale(0.3)).add(0, -0.25, 0);
        }

        int n(int base) {
            return Math.max(1, Math.round(base * power));
        }

        // ------------------------------------------------------------------ Pyromancie

        boolean traitDeFeu() {
            Vec3 from = hand();
            int travel = 6;
            if (age == 0) storm("pyro_cast", from);
            if (age <= travel) {
                double t = age / (double) travel;
                Vec3 head = from.lerp(end, t);
                burst(head, n(10), 0xFFC040, 0.32f, 0.04);
                burst(head, n(8), 0xFF3A00, 0.24f, 0.06);
                double len = head.distanceTo(from);
                for (double d = 0; d < len; d += 0.3) {
                    Vec3 p = from.add(end.subtract(from).normalize().scale(d));
                    double a = d * 2.2 + age * 0.9;
                    glow(p.add(right.scale(Math.cos(a) * 0.22)).add(up.scale(Math.sin(a) * 0.22)), 0xFFAA22, 0.14f, 0.8f, 8);
                    glow(p.add(right.scale(-Math.cos(a) * 0.22)).add(up.scale(-Math.sin(a) * 0.22)), 0xFF2A00, 0.14f, 0.8f, 8);
                }
                vanilla(ParticleTypes.FLAME, head, 4, 0.05);
            }
            if (age == travel) {
                storm("pyro_impact", end);
                sphereBurst(end, n(60), 0xFF8A1A, 0.3f, 0.35);
                sphereBurst(end, n(30), 0xFFE070, 0.22f, 0.2);
                vanilla(ParticleTypes.LAVA, end, 10, 0.2);
                vanilla(ParticleTypes.FLASH, end, 1, 0);
            }
            if (age > travel) {
                for (int i = 0; i < n(3); i++) rise(end.add(jitter(0.6)), 0xFF5A10, 0.18f, 0.06);
            }
            return age < 26;
        }

        boolean embrasement() {
            Vec3 c = caster();
            if (age == 0) {
                storm("pyro_nova", c);
                vanilla(ParticleTypes.FLASH, c.add(0, 1, 0), 1, 0);
            }
            if (age <= 10) {
                double r = 5.0 * Math.min(1.0, age / 8.0);
                ring(c.add(0, 0.2, 0), r, n(56), 0xFF7A10, 0.3f, 0.06);
                ring(c.add(0, 0.25, 0), r * 0.8, n(40), 0xFF2400, 0.24f, 0.04);
                vanilla(ParticleTypes.FLAME, c.add(0, 0.3, 0), n(12), r * 0.5);
            }
            if (age < 20) {
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * 2 * i / 8 + age * 0.05;
                    Vec3 base = c.add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5);
                    glow(base.add(0, age * 0.15, 0), 0xFF6A00, 0.35f, 0.9f, 14);
                    glow(base.add(0, age * 0.15 + 0.3, 0), 0xFFD060, 0.2f, 0.9f, 10);
                }
            }
            for (int i = 0; i < n(6); i++) rise(c.add(rnd.nextGaussian() * 2.5, 0.2, rnd.nextGaussian() * 2.5), 0xFF4A00, 0.16f, 0.08);
            return age < 34;
        }

        boolean peauDeBraise() {
            Vec3 c = caster();
            if (age == 0) storm("pyro_aura", c);
            for (int s = 0; s < 2; s++) {
                for (int i = 0; i < n(4); i++) {
                    double h = ((age * 0.08 + i * 0.25) % 2.2);
                    double a = age * 0.45 + i * 1.6 + s * Math.PI;
                    glow(c.add(Math.cos(a) * 0.7, h, Math.sin(a) * 0.7), s == 0 ? 0xFF7A00 : 0xFFD040, 0.2f, 0.85f, 12);
                }
            }
            if (age % 3 == 0) vanilla(ParticleTypes.SMALL_FLAME, c.add(0, 1, 0), 4, 0.4);
            return age < 60;
        }

        // ------------------------------------------------------------------ Luminomancie

        boolean lumiereGuerisseuse() {
            Vec3 c = caster();
            if (age == 0) storm("lumino_heal", c);
            if (age < 12) {
                double top = 9 - age * 0.75;
                for (int i = 0; i < n(10); i++) {
                    Vec3 p = c.add(rnd.nextGaussian() * 0.25, top + rnd.nextDouble() * 1.5, rnd.nextGaussian() * 0.25);
                    glow(p, 0xFFF2B0, 0.3f, 0.9f, 14);
                }
            }
            double r = 5.0 * Math.min(1.0, age / 12.0);
            if (age <= 14) ring(c.add(0, 0.15, 0), r, n(48), 0xFFE070, 0.22f, 0.02);
            ring(c.add(0, 2.35, 0), 0.55, 18, 0xFFF6C8, 0.14f, 0);
            for (int i = 0; i < n(5); i++) {
                Vec3 p = c.add(rnd.nextGaussian() * 2.5, rnd.nextDouble() * 0.5, rnd.nextGaussian() * 2.5);
                spark(p, 0xFFFFE0, 0.12f, 30, 0, 0.05, 0);
            }
            if (age % 6 == 0) vanilla(ParticleTypes.HEART, c.add(0, 2, 0), 1, 0.4);
            return age < 40;
        }

        boolean eblouissement() {
            Vec3 c = chest();
            if (age == 0) {
                storm("lumino_flash", c);
                for (int i = 0; i < 3; i++) vanilla(ParticleTypes.FLASH, c, 1, 0.5);
            }
            if (age <= 7) {
                double r = 6.0 * age / 7.0;
                fibSphere(c, r, n(90), 0xFFFFFF, 0.28f);
                fibSphere(c, r * 0.85, n(50), 0xFFF0A0, 0.2f);
            }
            if (age < 16) {
                for (int i = 0; i < n(8); i++) spark(c.add(jitter(5)), 0xFFFFFF, 0.15f, 20, 0, 0, 0);
            }
            return age < 22;
        }

        boolean revelation() {
            Vec3 c = caster();
            if (age == 0) storm("lumino_reveal", c);
            if (age <= 22) {
                double r = 24.0 * age / 22.0;
                int pts = Math.min(220, (int) (r * 8) + 16);
                ring(c.add(0, 0.3, 0), r, pts, 0x8FF0FF, 0.25f, 0);
                ring(c.add(0, 0.5, 0), r * 0.97, pts / 2, 0xFFE38A, 0.18f, 0);
            }
            if (age < 50) {
                double a = age * 0.12;
                Vec3 eye = c.add(0, 3.2, 0);
                for (int i = 0; i < 24; i++) {
                    double t = Math.PI * 2 * i / 24 + a;
                    glow(eye.add(Math.cos(t) * 1.4, Math.sin(t * 2) * 0.12, Math.sin(t) * 1.4), 0x9FF6FF, 0.12f, 0.9f, 4);
                }
                glow(eye, 0xFFFFFF, 0.6f, 0.9f, 4);
            }
            return age < 52;
        }

        // ------------------------------------------------------------------ Hématomancie

        boolean drainDeSang() {
            Vec3 to = chest();
            if (age == 0) storm("hemato_drain", end);
            if (age < 18) {
                for (int s = 0; s < n(10); s++) {
                    double t = rnd.nextDouble();
                    Vec3 base = end.lerp(to, t);
                    double w = Math.sin(t * Math.PI) * 0.6;
                    double a = t * 9 + s * 0.7 + age * 0.4;
                    Vec3 p = base.add(right.scale(Math.cos(a) * w)).add(up.scale(Math.sin(a) * w));
                    Vec3 v = to.subtract(p).normalize().scale(0.25);
                    glow(p, s % 3 == 0 ? 0x3A0008 : 0xB00018, 0.22f, 0.9f, 10, v.x, v.y, v.z);
                }
            }
            if (age >= 10 && age < 26) {
                ring(to, 0.8 - (age - 10) * 0.04, 20, 0xE01030, 0.18f, 0);
            }
            if (age == 14) {
                storm("hemato_absorb", to);
                sphereBurst(to, n(24), 0xFF2040, 0.2f, 0.08);
            }
            return age < 28;
        }

        boolean lameDeSang() {
            Vec3 from = hand();
            int travel = 6;
            if (age == 0) storm("hemato_cast", from);
            if (age <= travel) {
                Vec3 head = from.lerp(end, age / (double) travel);
                for (int i = 0; i <= 18; i++) {
                    double a = Math.toRadians(-75 + i * (150.0 / 18));
                    Vec3 p = head.add(right.scale(Math.sin(a) * 1.2)).add(up.scale((Math.cos(a) - 0.6) * 0.5))
                            .subtract(dir.scale(Math.cos(a) * 0.4));
                    glow(p, 0xFF1030, 0.26f, 0.95f, 8);
                    glow(p.subtract(dir.scale(0.4)), 0x5A0010, 0.2f, 0.8f, 10);
                }
            }
            if (age == travel) {
                storm("hemato_slash", end);
                sphereBurst(end, n(40), 0xC00020, 0.26f, 0.3);
                vanilla(ParticleTypes.SWEEP_ATTACK, end, 2, 0.3);
                vanilla(ParticleTypes.DAMAGE_INDICATOR, end, 6, 0.3);
            }
            return age < 18;
        }

        boolean pacteDeSang() {
            Vec3 c = caster().add(0, 0.12, 0);
            if (age == 0) storm("hemato_pact", c);
            double prog = Math.min(1.0, age / 12.0);
            ring(c, 2.2, n(44), 0xB00018, 0.22f, 0);
            Vec3[] star = new Vec3[5];
            for (int i = 0; i < 5; i++) {
                double a = -Math.PI / 2 + i * Math.PI * 2 / 5;
                star[i] = c.add(Math.cos(a) * 2.2, 0, Math.sin(a) * 2.2);
            }
            for (int i = 0; i < 5; i++) {
                Vec3 a = star[i], b = star[(i + 2) % 5];
                for (double t = 0; t <= prog; t += 0.06) glow(a.lerp(b, t), 0xE01020, 0.18f, 0.9f, 4);
            }
            if (age > 10) {
                for (int i = 0; i < n(6); i++) {
                    double h = ((age - 10) * 0.12 + i * 0.35) % 2.4;
                    double a = age * 0.5 + i * 1.05;
                    glow(caster().add(Math.cos(a) * 0.8, h, Math.sin(a) * 0.8), 0x8A0010, 0.24f, 0.9f, 12);
                }
                if (age % 2 == 0) vanilla(ParticleTypes.CRIMSON_SPORE, caster().add(0, 1, 0), 6, 0.8);
            }
            return age < 50;
        }

        // ------------------------------------------------------------------ Dragons primordiaux

        boolean souffle(boolean blanc) {
            Entity e = level.getEntity(casterId);
            Vec3 mouth = (e != null ? e.getEyePosition() : origin.add(0, 1.6, 0)).add(dir.scale(0.8)).add(0, -0.1, 0);
            if (age == 0) storm(blanc ? "dragon_blanc_souffle" : "dragon_noir_souffle", mouth);
            if (age < 22) {
                int[] cols = blanc ? new int[]{0x9FDBFF, 0xFFFFFF, 0x3A7BFF} : new int[]{0xFF2020, 0xFF7A00, 0x4A0000};
                for (int i = 0; i < n(34); i++) {
                    double speed = 0.6 + rnd.nextDouble() * 0.5;
                    Vec3 v = dir.add(rnd.nextGaussian() * 0.13, rnd.nextGaussian() * 0.13, rnd.nextGaussian() * 0.13)
                            .normalize().scale(speed);
                    glow(mouth, cols[i % 3], 0.3f + rnd.nextFloat() * 0.25f, 0.85f, 16, v.x, v.y, v.z);
                }
                for (int i = 0; i < n(8); i++) {
                    Vec3 v = dir.add(rnd.nextGaussian() * 0.15, rnd.nextGaussian() * 0.15, rnd.nextGaussian() * 0.15).scale(0.7);
                    level.addParticle(blanc ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, true,
                            mouth.x, mouth.y, mouth.z, v.x, v.y, v.z);
                    if (blanc) level.addParticle(ParticleTypes.SNOWFLAKE, true, mouth.x, mouth.y, mouth.z, v.x, v.y, v.z);
                }
                if (!blanc && age % 3 == 0) lightning(mouth, end, 0xFFE0E0, 0xFF2030);
                if (blanc && age % 4 == 0) {
                    for (int i = 0; i < n(12); i++) spark(end.add(jitter(2.5)), 0xDFF4FF, 0.18f, 26, 0, -0.02, 0);
                }
            }
            if (age == 10) {
                storm(blanc ? "dragon_blanc_impact" : "dragon_noir_impact", end);
                sphereBurst(end, n(50), blanc ? 0xBFE8FF : 0xFF3020, 0.3f, 0.3);
            }
            return age < 30;
        }

        boolean rugissement(boolean blanc) {
            Vec3 c = caster();
            int main = blanc ? 0x9FDBFF : 0xFF2A2A;
            int accent = blanc ? 0xFFFFFF : 0x2A0000;
            if (age == 0) {
                storm(blanc ? "dragon_blanc_rugissement" : "dragon_noir_rugissement", c);
                vanilla(ParticleTypes.SONIC_BOOM, c.add(0, 1.4, 0), 1, 0);
            }
            for (int w = 0; w < 3; w++) {
                int start = w * 5;
                int local = age - start;
                if (local < 0 || local > 10) continue;
                double r = 8.0 * local / 10.0;
                ring(c.add(0, 0.4 + w * 0.5, 0), r, n(64), main, 0.32f, 0.02);
                ring(c.add(0, 0.5 + w * 0.5, 0), r * 0.92, n(32), accent, 0.22f, 0);
            }
            if (age < 14) {
                for (int i = 0; i < n(10); i++) {
                    Vec3 v = new Vec3(rnd.nextGaussian(), 0.2, rnd.nextGaussian()).normalize().scale(0.6);
                    glow(c.add(0, 1.4, 0), i % 2 == 0 ? main : accent, 0.28f, 0.9f, 14, v.x, v.y, v.z);
                }
                if (blanc) vanilla(ParticleTypes.SNOWFLAKE, c.add(0, 1, 0), 10, 3);
                else vanilla(ParticleTypes.ELECTRIC_SPARK, c.add(0, 1, 0), 12, 3);
            }
            return age < 32;
        }

        boolean ailes(boolean blanc) {
            Entity e = level.getEntity(casterId);
            Vec3 c = e != null ? e.position() : origin;
            float yaw = e != null ? e.getYRot() : 0f;
            Vec3 fwd = Vec3.directionFromRotation(0, yaw);
            Vec3 side = fwd.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 back = fwd.scale(-0.45);
            Vec3 shoulder = c.add(0, 1.35, 0).add(back);
            int membrane = blanc ? 0xBFE8FF : 0x3A0006;
            int edge = blanc ? 0xFFFFFF : 0xFF2020;

            if (age == 0) {
                storm(blanc ? "dragon_blanc_ailes" : "dragon_noir_ailes", c);
                ring(c.add(0, 0.2, 0), 1.0, n(40), edge, 0.3f, 0.25);
                vanilla(ParticleTypes.CLOUD, c, 30, 1.5);
            }
            if (age < 32) {
                double flap = Math.sin(age * 0.55) * 0.7;
                for (int sgn = -1; sgn <= 1; sgn += 2) {
                    for (int i = 0; i <= 16; i++) {
                        double span = i / 16.0;
                        double out = span * 3.4 * Math.cos(flap);
                        double rise = span * 1.7 * Math.sin(flap) + Math.sin(span * Math.PI) * 0.55;
                        Vec3 bone = shoulder.add(side.scale(sgn * out)).add(0, rise, 0).add(back.scale(span * 0.8));
                        glow(bone, edge, 0.22f, 0.95f, 3);
                        int drops = (int) ((1 - span) * 5) + 1;
                        for (int k = 1; k <= drops; k++) {
                            glow(bone.add(0, -k * 0.28 * (1.2 - span), 0).add(back.scale(0.12 * k)), membrane, 0.2f, 0.7f, 3);
                        }
                    }
                }
                if (age % 2 == 0) {
                    for (int i = 0; i < n(4); i++) {
                        spark(shoulder.add(side.scale((rnd.nextDouble() - 0.5) * 6)).add(0, rnd.nextDouble(), 0),
                                edge, 0.16f, 30, 0, -0.04, 0);
                    }
                }
                if (!blanc && age % 6 == 0) {
                    Vec3 a = c.add(rnd.nextGaussian() * 4, 6, rnd.nextGaussian() * 4);
                    lightning(a, a.add(rnd.nextGaussian(), -6, rnd.nextGaussian()), 0xFFFFFF, 0xFF2030);
                }
            }
            return age < 34;
        }

        // ------------------------------------------------------------------ Furie Nocturne
        // plasma violet et bleu électrique, cœur blanc, ombre noire

        static final int PLASMA_CORE = 0xF4EEFF;
        static final int PLASMA_VIOLET = 0x8A4DFF;
        static final int PLASMA_BLUE = 0x3AA8FF;
        static final int SHADOW = 0x14001F;

        /** Une boule de plasma qui part de la gueule, file vers la cible et explose. Renvoie true à l'impact. */
        boolean plasmaShot(Vec3 from, Vec3 to, int localAge, int travel, double sway) {
            if (localAge < 0) return false;
            if (localAge == 0) {
                storm("fury_cast", from);
                burst(from, n(16), PLASMA_VIOLET, 0.3f, 0.12);
            }
            if (localAge <= travel) {
                double t = localAge / (double) travel;
                Vec3 path = to.subtract(from);
                Vec3 head = from.add(path.scale(t)).add(up.scale(Math.sin(t * Math.PI) * sway));
                glow(head, PLASMA_CORE, 0.55f, 1f, 4);
                glow(head, PLASMA_VIOLET, 0.9f, 0.7f, 5);
                glow(head, PLASMA_BLUE, 1.3f, 0.35f, 6);
                burst(head, n(10), PLASMA_BLUE, 0.22f, 0.08);
                double prevT = Math.max(0, (localAge - 1) / (double) travel);
                Vec3 prev = from.add(path.scale(prevT)).add(up.scale(Math.sin(prevT * Math.PI) * sway));
                double seg = prev.distanceTo(head);
                for (double d = 0; d < seg; d += 0.25) {
                    Vec3 p = prev.lerp(head, d / Math.max(0.01, seg));
                    double a = (prevT + d) * 14 + age;
                    glow(p, PLASMA_VIOLET, 0.3f, 0.85f, 10);
                    glow(p.add(right.scale(Math.cos(a) * 0.3)).add(up.scale(Math.sin(a) * 0.3)), PLASMA_BLUE, 0.16f, 0.9f, 12);
                    glow(p.add(right.scale(-Math.cos(a) * 0.3)).add(up.scale(-Math.sin(a) * 0.3)), PLASMA_CORE, 0.12f, 0.9f, 8);
                }
            }
            if (localAge == travel) {
                plasmaExplosion(to, 1f);
                return true;
            }
            return false;
        }

        void plasmaExplosion(Vec3 at, float scale) {
            storm("fury_impact", at);
            vanilla(ParticleTypes.FLASH, at, 2, 0.2);
            glow(at, PLASMA_CORE, 2.2f * scale, 0.9f, 6);
            sphereBurst(at, n((int) (70 * scale)), PLASMA_VIOLET, 0.35f, 0.42 * scale);
            sphereBurst(at, n((int) (50 * scale)), PLASMA_BLUE, 0.28f, 0.3 * scale);
            sphereBurst(at, n((int) (25 * scale)), PLASMA_CORE, 0.22f, 0.18 * scale);
            ring(at.add(0, 0.1, 0), 0.6, n(40), PLASMA_BLUE, 0.3f, 0);
            for (int i = 0; i < n(40); i++) {
                double a = Math.PI * 2 * i / n(40);
                Vec3 v = new Vec3(Math.cos(a), 0.05, Math.sin(a)).scale(0.55 * scale);
                glow(at.add(0, 0.15, 0), i % 2 == 0 ? PLASMA_VIOLET : PLASMA_BLUE, 0.3f, 0.9f, 14, v.x, v.y, v.z);
            }
            vanilla(ParticleTypes.REVERSE_PORTAL, at, 20, 0.8);
            vanilla(ParticleTypes.ELECTRIC_SPARK, at, 16, 0.8);
        }

        Vec3 mouth() {
            Entity e = level.getEntity(casterId);
            Vec3 eye = e != null ? e.getEyePosition() : origin.add(0, 1.6, 0);
            return eye.add(dir.scale(0.7)).add(0, -0.15, 0);
        }

        boolean tirPlasma() {
            plasmaShot(mouth(), end, age, 5, 0.0);
            if (age > 5 && age < 22) {
                for (int i = 0; i < n(3); i++) rise(end.add(jitter(1.2)), i % 2 == 0 ? PLASMA_VIOLET : PLASMA_BLUE, 0.16f, 0.05);
            }
            return age < 24;
        }

        boolean salvePlasma() {
            Vec3 from = mouth();
            for (int shot = 0; shot < 3; shot++) {
                Vec3 target = end.add(right.scale((shot - 1) * 1.2)).add(0, shot == 1 ? 0.3 : 0, 0);
                plasmaShot(from.add(right.scale((shot - 1) * 0.3)), target, age - shot * 6, 5, (shot - 1) * 0.6);
            }
            if (age == 0) {
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    glow(from.add(right.scale(Math.cos(a) * 0.6)).add(up.scale(Math.sin(a) * 0.6)), PLASMA_VIOLET, 0.2f, 0.9f, 12);
                }
            }
            return age < 34;
        }

        boolean piqueNocturne() {
            Vec3 start = origin.add(0, 1.0, 0);
            Vec3 arrive = end.add(0, 1.0, 0);
            int dive = 4;
            if (age == 0) {
                storm("fury_shadow", origin);
                for (int i = 0; i < n(40); i++) glow(start.add(jitter(1.4)), SHADOW, 0.45f, 0.9f, 20);
            }
            if (age <= dive) {
                double t = age / (double) dive;
                Vec3 head = start.lerp(arrive, t);
                double len = start.distanceTo(head);
                Vec3 d = arrive.subtract(start).normalize();
                for (double k = 0; k < len; k += 0.3) {
                    Vec3 p = start.add(d.scale(k));
                    glow(p.add(jitter(0.5)), SHADOW, 0.5f, 0.85f, 14);
                    glow(p, PLASMA_VIOLET, 0.18f, 0.9f, 10);
                }
                for (int sgn = -1; sgn <= 1; sgn += 2) {
                    for (int i = 0; i <= 10; i++) {
                        double span = i / 10.0;
                        Vec3 tip = head.add(right.scale(sgn * span * 2.4)).add(0, -span * span * 0.6, 0).subtract(d.scale(span * 0.8));
                        glow(tip, i == 10 ? PLASMA_BLUE : SHADOW, 0.3f, 0.95f, 6);
                    }
                }
            }
            if (age == dive) {
                storm("fury_dive", end);
                plasmaExplosion(end.add(0, 0.5, 0), 1.2f);
                vanilla(ParticleTypes.SONIC_BOOM, end.add(0, 1, 0), 1, 0);
            }
            if (age >= dive && age <= dive + 10) {
                double r = 4.0 * (age - dive) / 10.0;
                ring(end.add(0, 0.2, 0), r, n(56), PLASMA_VIOLET, 0.32f, 0.03);
                ring(end.add(0, 0.3, 0), r * 0.85, n(36), PLASMA_BLUE, 0.24f, 0);
            }
            return age < 22;
        }

        // ------------------------------------------------------------------ Sorts héréditaires

        Vec3 ground() {
            var hit = level.clip(new net.minecraft.world.level.ClipContext(end.add(0, 1, 0), end.add(0, -12, 0),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE,
                    net.minecraft.world.phys.shapes.CollisionContext.empty()));
            return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? end : hit.getLocation();
        }

        Vec3 groundPos;

        boolean luneDeSang() {
            if (groundPos == null) groundPos = ground();
            Vec3 g = groundPos;
            int fall = 14, impact = 20;
            if (age == 0) storm("hemato_moon", g.add(0, 9, 0));
            if (age < impact) ring(g.add(0, 0.1, 0), 5, n(56), 0x8A0010, 0.22f, 0);
            if (age <= impact) {
                double h = age < fall ? 9 : 9 - 9 * (age - fall) / (double) (impact - fall);
                double r = 1.8 * Math.min(1, age / 8.0);
                Vec3 m = g.add(0, h, 0);
                for (int i = 0; i < n(70); i++) {
                    double a = rnd.nextDouble() * Math.PI * 2, d = Math.sqrt(rnd.nextDouble()) * r;
                    double x = Math.cos(a) * d, y = Math.sin(a) * d;
                    boolean shadow = (x + r * 0.45) * (x + r * 0.45) + (y - r * 0.2) * (y - r * 0.2) < r * r * 0.55;
                    glow(m.add(right.scale(x)).add(0, y, 0), shadow ? 0x3A0008 : 0xE0102C, 0.35f, 0.9f, 3);
                }
                glow(m, 0xFF3048, (float) (r * 1.2), 0.35f, 3);
                for (int i = 0; i < n(4); i++) glow(m.add(jitter(r)), 0xB00018, 0.16f, 0.9f, 20, 0, -0.25, 0);
            }
            if (age == impact) {
                storm("hemato_moon_impact", g);
                sphereBurst(g.add(0, 0.5, 0), n(90), 0xD0102C, 0.35f, 0.45);
                sphereBurst(g.add(0, 0.5, 0), n(40), 0x3A0008, 0.4f, 0.25);
                vanilla(ParticleTypes.DAMAGE_INDICATOR, g.add(0, 1, 0), 12, 1.5);
            }
            if (age >= impact && age <= impact + 12) {
                double r = 5.0 * (age - impact) / 12.0;
                ring(g.add(0, 0.2, 0), r, n(60), 0xE0102C, 0.32f, 0.04);
                ring(g.add(0, 0.3, 0), r * 0.8, n(36), 0x3A0008, 0.3f, 0);
            }
            if (age > impact + 2 && age < impact + 18) {
                Vec3 to = chest();
                for (int s2 = 0; s2 < n(6); s2++) {
                    double t = rnd.nextDouble();
                    Vec3 pt = g.add(0, 1, 0).lerp(to, t).add(0, Math.sin(t * Math.PI) * 2, 0);
                    Vec3 v = to.subtract(pt).normalize().scale(0.3);
                    glow(pt, 0xFF2040, 0.2f, 0.9f, 10, v.x, v.y, v.z);
                }
            }
            return age < impact + 20;
        }

        boolean cometeDeFeu() {
            if (groundPos == null) groundPos = ground();
            Vec3 g = groundPos;
            int impact = 24;
            Vec3 sky = g.add(right.scale(-7)).add(0, 26, 0).subtract(dir.scale(4));
            if (age == 0) storm("pyro_comet_trail", sky);
            if (age < impact) {
                double warn = 1 + 5 * age / (double) impact;
                ring(g.add(0, 0.1, 0), warn, n(48), 0xFF5A00, 0.24f, 0);
                ring(g.add(0, 0.12, 0), 6, n(40), 0x7A1A00, 0.18f, 0);
                double t = age / (double) impact;
                t = t * t;
                Vec3 head = sky.lerp(g, t);
                Vec3 back = sky.subtract(g).normalize();
                glow(head, 0xFFF4C0, 1.1f, 1f, 3);
                glow(head, 0xFF8A1A, 2.0f, 0.7f, 4);
                glow(head, 0xFF2A00, 3.0f, 0.35f, 5);
                for (int i = 0; i < n(30); i++) {
                    double d = rnd.nextDouble() * 6;
                    Vec3 pt = head.add(back.scale(d)).add(jitter(0.5 + d * 0.15));
                    glow(pt, i % 3 == 0 ? 0xFFE070 : i % 3 == 1 ? 0xFF6A00 : 0xFF2400, (float) (0.5 - d * 0.06), 0.85f, 10);
                }
                vanilla(ParticleTypes.LARGE_SMOKE, head.add(back.scale(2)), 4, 0.4);
                vanilla(ParticleTypes.LAVA, head, 2, 0.3);
            }
            if (age == impact) {
                storm("pyro_comet_impact", g);
                vanilla(ParticleTypes.FLASH, g.add(0, 1, 0), 3, 0.5);
                sphereBurst(g.add(0, 0.5, 0), n(120), 0xFF7A1A, 0.4f, 0.6);
                sphereBurst(g.add(0, 0.5, 0), n(60), 0xFFE070, 0.3f, 0.35);
                for (int i = 0; i < n(30); i++) {
                    Vec3 v = new Vec3(rnd.nextGaussian() * 0.25, 0.5 + rnd.nextDouble() * 0.5, rnd.nextGaussian() * 0.25);
                    glow(g.add(0, 0.3, 0), 0xFF4A00, 0.3f, 0.9f, 30, v.x, v.y, v.z);
                }
            }
            if (age >= impact && age <= impact + 14) {
                double r = 6.5 * (age - impact) / 14.0;
                ring(g.add(0, 0.2, 0), r, n(70), 0xFF6A00, 0.36f, 0.05);
                ring(g.add(0, 0.25, 0), r * 0.85, n(40), 0xFFD060, 0.26f, 0);
            }
            if (age > impact && age < impact + 30) {
                for (int i = 0; i < n(5); i++) rise(g.add(rnd.nextGaussian() * 2.5, 0.2, rnd.nextGaussian() * 2.5), 0xFF4A00, 0.2f, 0.08);
            }
            return age < impact + 32;
        }

        boolean laserDivin() {
            Entity e = level.getEntity(casterId);
            if (e == null) return age < 64;
            Vec3 eye = e.getEyePosition();
            Vec3 look = e.getLookAngle();
            Vec3 tip = eye.add(look.scale(24));
            var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, tip,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, e));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) tip = hit.getLocation();
            Vec3 from = eye.add(look.scale(0.7)).add(0, -0.25, 0);
            if (age == 0) storm("lumino_laser_charge", from);
            if (age < 62) {
                double len = from.distanceTo(tip);
                Vec3 d = tip.subtract(from).normalize();
                Vec3 r = d.cross(new Vec3(0, 1, 0));
                if (r.lengthSqr() < 1.0E-4) r = new Vec3(1, 0, 0);
                r = r.normalize();
                Vec3 u2 = r.cross(d).normalize();
                float pulse = 1f + 0.25f * (float) Math.sin(age * 0.9);
                for (double k = 0; k < len; k += 0.35) {
                    Vec3 pt = from.add(d.scale(k));
                    glow(pt, 0xFFFFFF, 0.18f * pulse, 1f, 2);
                    glow(pt, 0xFFE38A, 0.45f * pulse, 0.5f, 2);
                    double a = k * 1.6 - age * 0.8;
                    glow(pt.add(r.scale(Math.cos(a) * 0.35)).add(u2.scale(Math.sin(a) * 0.35)), 0x8FF0FF, 0.12f, 0.9f, 4);
                }
                ring2(from, d, r, u2, 0.45 + 0.1 * Math.sin(age * 0.5), 18, 0xFFE38A);
                burst(tip, n(10), 0xFFFFFF, 0.25f, 0.15);
                if (age % 3 == 0) storm("lumino_laser_hit", tip);
                for (int i = 0; i < n(3); i++) spark(tip.add(jitter(0.8)), 0xFFF6C8, 0.15f, 18, 0, 0.05, 0);
            }
            return age < 64;
        }

        void ring2(Vec3 c, Vec3 axis, Vec3 a, Vec3 b, double r, int pts, int rgb) {
            for (int i = 0; i < pts; i++) {
                double t = Math.PI * 2 * i / pts + age * 0.2;
                glow(c.add(a.scale(Math.cos(t) * r)).add(b.scale(Math.sin(t) * r)), rgb, 0.12f, 0.9f, 3);
            }
        }

        // ------------------------------------------------------------------ primitives

        void storm(String name, Vec3 pos) {
            StormEmitters.spawn(name, pos);
        }

        void glow(Vec3 p, int rgb, float size, float alpha, int life) {
            glow(p, rgb, size, alpha, life, 0, 0, 0);
        }

        void glow(Vec3 p, int rgb, float size, float alpha, int life, double vx, double vy, double vz) {
            ParticleOptions o = ArsParticles.glow(rgb, size, alpha, life, false);
            if (o == null) o = dust(rgb, size * 5f);
            level.addParticle(o, true, p.x, p.y, p.z, vx, vy, vz);
        }

        void spark(Vec3 p, int rgb, float scale, int life, double vx, double vy, double vz) {
            ParticleOptions o = ArsParticles.sparkle(rgb, scale, life);
            if (o == null) o = dust(rgb, 0.6f);
            level.addParticle(o, true, p.x, p.y, p.z, vx, vy, vz);
        }

        static ParticleOptions dust(int rgb, float size) {
            float s = Math.max(0.4f, Math.min(2.5f, size));
            return new DustParticleOptions(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), s);
        }

        void vanilla(ParticleOptions type, Vec3 c, int count, double spread) {
            for (int i = 0; i < count; i++) {
                level.addParticle(type, true, c.x + rnd.nextGaussian() * spread, c.y + rnd.nextGaussian() * spread * 0.5,
                        c.z + rnd.nextGaussian() * spread, rnd.nextGaussian() * 0.02, 0.03, rnd.nextGaussian() * 0.02);
            }
        }

        Vec3 jitter(double r) {
            return new Vec3(rnd.nextGaussian() * r * 0.5, rnd.nextGaussian() * r * 0.5, rnd.nextGaussian() * r * 0.5);
        }

        void burst(Vec3 c, int count, int rgb, float size, double speed) {
            for (int i = 0; i < count; i++) {
                Vec3 v = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize().scale(speed * rnd.nextDouble());
                glow(c, rgb, size, 0.9f, 10, v.x, v.y, v.z);
            }
        }

        void sphereBurst(Vec3 c, int count, int rgb, float size, double speed) {
            for (int i = 0; i < count; i++) {
                Vec3 v = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize().scale(speed);
                glow(c, rgb, size, 0.9f, 18, v.x, v.y, v.z);
            }
        }

        void rise(Vec3 p, int rgb, float size, double speed) {
            glow(p, rgb, size, 0.85f, 20, rnd.nextGaussian() * 0.01, speed, rnd.nextGaussian() * 0.01);
        }

        void ring(Vec3 c, double r, int points, int rgb, float size, double upSpeed) {
            if (r <= 0.05) return;
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points;
                glow(c.add(Math.cos(a) * r, 0, Math.sin(a) * r), rgb, size, 0.9f, 6, 0, upSpeed, 0);
            }
        }

        void fibSphere(Vec3 c, double r, int points, int rgb, float size) {
            if (r <= 0.05) return;
            double golden = Math.PI * (3 - Math.sqrt(5));
            for (int i = 0; i < points; i++) {
                double y = 1 - (i / (double) (points - 1)) * 2;
                double rad = Math.sqrt(1 - y * y);
                double t = golden * i;
                glow(c.add(Math.cos(t) * rad * r, y * r, Math.sin(t) * rad * r), rgb, size, 0.9f, 5);
            }
        }

        void lightning(Vec3 a, Vec3 b, int core, int halo) {
            Vec3 prev = a;
            int segs = 10;
            for (int i = 1; i <= segs; i++) {
                Vec3 next = a.lerp(b, i / (double) segs);
                if (i < segs) next = next.add(jitter(0.9));
                double len = prev.distanceTo(next);
                for (double d = 0; d < len; d += 0.2) {
                    Vec3 p = prev.lerp(next, d / len);
                    glow(p, core, 0.12f, 1f, 3);
                    glow(p, halo, 0.3f, 0.5f, 4);
                }
                prev = next;
            }
            vanilla(ParticleTypes.ELECTRIC_SPARK, b, 6, 0.4);
        }
    }
}
