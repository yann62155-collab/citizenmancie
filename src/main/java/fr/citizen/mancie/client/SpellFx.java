package fr.citizen.mancie.client;

import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.client.compat.StormEmitters;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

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
                for (double d = 0; d < len; d += 0.55) {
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
            if (age >= 4 && age < 18 && age % 2 == 0) geyser(caster(), 0xFF7A1A, 0xFFE070);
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
            if (age % 2 == 0) sparkRain(caster(), 2.0, 0xFFB040, 4.5);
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
            if (age < 20) sparkRain(chest(), 5.0, 0xFFFFFF, 6);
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
            if (age < 50 && age % 2 == 0) runeCircle(c.add(0, 0.08, 0), 2.6, 0xFFE38A, 0x8FF0FF, Math.min(1, age / 8.0));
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
            if (age < 18) {
                Vec3 to2 = chest();
                double len = end.distanceTo(to2);
                for (double d = 0; d < len; d += 0.5) {
                    Vec3 pt = end.lerp(to2, d / len).add(0, Math.sin(d * 3 + age) * 0.06, 0);
                    glow(pt, 0x8A0010, 0.3f, 0.5f, 2);
                    glow(pt, 0xFF4060, 0.1f, 1f, 2);
                }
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
                for (int i = 0; i < n(8); i++) {
                    double speed = 0.6 + rnd.nextDouble() * 0.5;
                    Vec3 v = dir.add(rnd.nextGaussian() * 0.13, rnd.nextGaussian() * 0.13, rnd.nextGaussian() * 0.13)
                            .normalize().scale(speed);
                    glow(mouth, cols[i % 3], 0.3f + rnd.nextFloat() * 0.25f, 0.85f, 16, v.x, v.y, v.z);
                }
                jet(mouth, dir, 0.75, 0.16, blanc ? 0x8FD3FF : 0xFF3A10, 0.28f, 16, false);
                jet(mouth, dir, 0.9, 0.12, blanc ? 0xFFFFFF : 0xFFB040, 0.16f, 14, true);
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
            if (blanc && age < 26) sparkRain(c, 7.0, 0xE6F6FF, 8);
            if (!blanc && age < 20 && age % 4 == 0) {
                Vec3 a = c.add(rnd.nextGaussian() * 4, 7, rnd.nextGaussian() * 4);
                lightning(a, a.add(rnd.nextGaussian(), -7, rnd.nextGaussian()), 0xFFFFFF, 0xFF2030);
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
            if (age > 4 && age % 2 == 0) sparkRain(end, 3.0, 0x9A5CFF, 7);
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
            // centré sur le lanceur : pentagramme à ses pieds, lune rouge immobile au-dessus
            if (groundPos == null) groundPos = caster();
            Vec3 g = groundPos.add(0, 0.08, 0);
            int form = 16, fall = 20, impact = 26;
            double R = 7.0;
            // --- pentagramme géant qui se trace au sol
            double prog = Math.min(1.0, age / (double) form);
            if (age == 0) storm("hemato_moon", g.add(0, 7.5, 0));
            if (age < impact + 18 && age % 2 == 0) {
                ring(g, R * Math.min(1, prog * 1.4), n(110), 0xC00020, 0.3f, 0);
                ring(g, (R - 0.5) * Math.min(1, prog * 1.4), n(90), 0x5A0010, 0.24f, 0);
                ring(g, R * 0.38 * prog, n(40), 0xE0102C, 0.22f, 0);
                Vec3[] st = new Vec3[5];
                for (int k = 0; k < 5; k++) {
                    double a = -Math.PI / 2 + k * Math.PI * 2 / 5 + age * 0.004;
                    st[k] = g.add(Math.cos(a) * R, 0, Math.sin(a) * R);
                }
                for (int k = 0; k < 5; k++) {
                    Vec3 a = st[k], b = st[(k + 2) % 5];
                    for (double t = 0; t <= prog; t += 0.05) glow(a.lerp(b, t), 0xFF1A38, 0.24f, 0.95f, 3);
                    if (prog >= 1) ring(st[k], 0.9, 24, 0xFF3048, 0.2f, 0.01);
                }
                for (int k = 0; k < n(6); k++) rise(g.add(rnd.nextGaussian() * R * 0.5, 0, rnd.nextGaussian() * R * 0.5), 0x8A0010, 0.2f, 0.05);
            }
            // --- la lune de sang apparaît au-dessus du lanceur et reste suspendue
            if (age < impact + 22) {
                double r = 2.6 * Math.min(1, age / 10.0) * (age > impact + 12 ? Math.max(0, 1 - (age - impact - 12) / 10.0) : 1);
                Vec3 m = g.add(0, 7.5 + Math.sin(age * 0.15) * 0.15, 0);
                for (int k = 0; k < n(110); k++) {
                    Vec3 u = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize();
                    double d = r * (0.75 + 0.25 * rnd.nextDouble());
                    double x = u.x * d, y = u.y * d, z = u.z * d;
                    boolean shadow = (x + r * 0.5) * (x + r * 0.5) + (y - r * 0.25) * (y - r * 0.25) + z * z < r * r * 0.5;
                    glow(m.add(x, y, z), shadow ? 0x2A0006 : (k % 5 == 0 ? 0xFF4A60 : 0xD0102C), 0.45f, 0.9f, 3);
                }
                glow(m, 0xFF3048, (float) (r * 1.3), 0.4f, 3);
                if (age >= fall && age <= impact) glow(m, 0xFF5070, (float) (r * 2.2), 0.25f, 3);
                for (int k = 0; k < n(4); k++) glow(m.add(jitter(r)), 0xB00018, 0.18f, 0.9f, 22, 0, -0.3, 0);
                if (age == impact) {
                    vanilla(ParticleTypes.FLASH, m, 1, 0);
                    for (double y = 0; y < 7.5; y += 0.35) glow(m.add(0, -y, 0), 0xFF2040, 0.5f, 0.8f, 6);
                }
            }
            // --- impact : piques de sang qui jaillissent du pentagramme
            if (age == impact) {
                storm("hemato_moon_impact", g);
                vanilla(ParticleTypes.FLASH, g.add(0, 1, 0), 1, 0);
                sphereBurst(g.add(0, 0.6, 0), n(140), 0xD0102C, 0.4f, 0.55);
                vanilla(ParticleTypes.SONIC_BOOM, g.add(0, 1, 0), 1, 0);
            }
            if (age >= impact && age < impact + 22) {
                int local = age - impact;
                double grow = Math.min(1.0, local / 4.0);
                double fade = local > 14 ? 1 - (local - 14) / 8.0 : 1;
                for (int k = 0; k < 15; k++) {
                    double a, d;
                    if (k < 5) { a = -Math.PI / 2 + k * Math.PI * 2 / 5; d = R; }
                    else { a = (k * 2.399) % (Math.PI * 2); d = 1.5 + (k % 5) * 1.0; }
                    Vec3 base = g.add(Math.cos(a) * d, 0, Math.sin(a) * d);
                    double hgt = (k < 5 ? 4.2 : 2.4 + (k % 3) * 0.5) * grow;
                    for (double y = 0; y < hgt; y += 0.25) {
                        double taper = 1 - y / Math.max(0.1, hgt);
                        glow(base.add(0, y, 0), y > hgt - 0.5 ? 0xFF4A60 : 0xA00018, (float) (0.16 + 0.5 * taper), (float) (0.95 * fade), 3);
                        if (taper > 0.6) glow(base.add(0, y, 0), 0x3A0006, (float) (0.9 * taper), (float) (0.35 * fade), 3);
                    }
                }
                double r = R * Math.min(1, local / 10.0);
                if (local <= 10) ring(g.add(0, 0.2, 0), r, n(100), 0xFF2040, 0.34f, 0.05);
            }
            if (age > impact + 3 && age < impact + 22) {
                Vec3 to = chest();
                for (int k = 0; k < n(5); k++) {
                    double t = rnd.nextDouble();
                    Vec3 pt = g.add(0, 1, 0).lerp(to, t).add(0, Math.sin(t * Math.PI) * 2.5, 0);
                    Vec3 v = to.subtract(pt).normalize().scale(0.3);
                    glow(pt, 0xFF2040, 0.22f, 0.9f, 10, v.x, v.y, v.z);
                }
            }
            return age < impact + 24;
        }

        boolean cometeDeFeu() {
            if (groundPos == null) groundPos = ground();
            Vec3 g = groundPos;
            Vec3 c = caster();
            int impact = 24;
            // --- le feu entoure le lanceur pendant l'incantation
            if (age == 0) storm("pyro_aura", c);
            if (age < impact + 6) {
                double grow = Math.min(1.0, age / 6.0);
                ring(c.add(0, 0.1, 0), 2.2 * grow, n(64), 0xFF5A00, 0.32f, 0.04);
                ring(c.add(0, 0.12, 0), 1.6 * grow, n(40), 0xFFC040, 0.24f, 0.06);
                for (int k = 0; k < 10; k++) {
                    double a = Math.PI * 2 * k / 10 + age * 0.22;
                    for (double y = 0; y < 2.6 * grow; y += 0.35) {
                        double rr = 2.2 - y * 0.25;
                        double aa = a + y * 0.9;
                        glow(c.add(Math.cos(aa) * rr, y, Math.sin(aa) * rr), y < 1 ? 0xFF4A00 : 0xFFB040,
                                (float) (0.34 - y * 0.08), 0.9f, 3);
                    }
                }
                vanilla(ParticleTypes.FLAME, c.add(0, 0.2, 0), 1, 2.0);
                if (age % 3 == 0) brush("fx_embers", c, 0xFF8A20, 0.24f, 0.95f, 22, 0, 0.12, 0, 2.2, 1.5f, 1.2f, 0);
            }
            // --- cercle d'alerte et comète
            Vec3 sky = g.add(right.scale(-8)).add(0, 28, 0).subtract(dir.scale(4));
            if (age == 0) storm("pyro_comet_trail", sky);
            if (age < impact) {
                double warn = 1 + 5 * age / (double) impact;
                ring(g.add(0, 0.1, 0), warn, n(56), 0xFF5A00, 0.26f, 0);
                ring(g.add(0, 0.12, 0), 6, n(50), 0x7A1A00, 0.2f, 0);
                double t = age / (double) impact;
                t = t * t;
                Vec3 head = sky.lerp(g, t);
                Vec3 back = sky.subtract(g).normalize();
                glow(head, 0xFFF4C0, 1.3f, 1f, 3);
                glow(head, 0xFF8A1A, 2.4f, 0.7f, 4);
                glow(head, 0xFF2A00, 3.4f, 0.35f, 5);
                for (int k = 0; k < n(26); k++) {
                    double d = rnd.nextDouble() * 7;
                    Vec3 pt = head.add(back.scale(d)).add(jitter(0.5 + d * 0.15));
                    glow(pt, k % 3 == 0 ? 0xFFE070 : k % 3 == 1 ? 0xFF6A00 : 0xFF2400, (float) (0.55 - d * 0.06), 0.85f, 10);
                }
                vanilla(ParticleTypes.LARGE_SMOKE, head.add(back.scale(2)), 1, 0.4);
            }
            if (age == impact) {
                storm("pyro_comet_impact", g);
                vanilla(ParticleTypes.FLASH, g.add(0, 1, 0), 1, 0.5);
                vanilla(ParticleTypes.SONIC_BOOM, g.add(0, 1, 0), 1, 0);
                sphereBurst(g.add(0, 0.5, 0), n(140), 0xFF7A1A, 0.45f, 0.65);
                brush("fx_burst_big", g.add(0, 0.3, 0), 0xFFE070, 0.35f, 0.95f, 30, 0, 0.6, 0, 0.3, -1.2f, 1.2f, 0);
            }
            if (age >= impact && age <= impact + 14) {
                double r = 6.5 * (age - impact) / 14.0;
                ring(g.add(0, 0.2, 0), r, n(90), 0xFF6A00, 0.38f, 0.05);
                ring(g.add(0, 0.25, 0), r * 0.85, n(50), 0xFFD060, 0.28f, 0);
            }
            if (age > impact && age < impact + 30 && age % 2 == 0) {
                brush("fx_embers", g, 0xFF5A00, 0.24f, 0.95f, 24, 0, 0.1, 0, 4.5, 1.2f, 1.2f, 0);
            }
            if (age >= impact && age < impact + 14 && age % 2 == 0) geyser(g, 0xFF5A00, 0xFFE070);
            return age < impact + 32;
        }

        /** Cathédrale de lumière qui se matérialise autour du lanceur. */
        void cathedrale(Vec3 c, Vec3 fwd, Vec3 side, double m, float fade) {
            int gold = 0xFFE38A, white = 0xFFFFFF, sky = 0x9FF0FF;
            double H = 6.5 * m;
            // dallage runique
            ring(c.add(0, 0.08, 0), 3.4 * Math.min(1, m * 1.5), n(70), gold, 0.24f, 0);
            ring(c.add(0, 0.1, 0), 2.6 * Math.min(1, m * 1.5), n(50), sky, 0.18f, 0);
            // six piliers
            double[] along = {-2.4, 0, 2.4};
            for (double z : along) {
                for (int sgn = -1; sgn <= 1; sgn += 2) {
                    Vec3 base = c.add(side.scale(sgn * 2.8)).add(fwd.scale(z));
                    for (double y = 0; y < H; y += 0.3) {
                        glow(base.add(0, y, 0), y > H - 0.6 ? white : gold, 0.32f, 0.95f * fade, 3);
                        if (((int) (y / 0.3)) % 3 == 0) glow(base.add(0, y, 0), sky, 0.7f, 0.25f * fade, 3);
                    }
                }
                // arc entre les deux piliers
                if (m > 0.6) {
                    double am = (m - 0.6) / 0.4;
                    Vec3 mid = c.add(fwd.scale(z)).add(0, H, 0);
                    for (int k = 0; k <= 20; k++) {
                        double a = Math.PI * k / 20;
                        if (k / 20.0 > am) break;
                        glow(mid.add(side.scale(Math.cos(a) * 2.8)).add(0, Math.sin(a) * 2.0, 0), gold, 0.3f, 0.95f * fade, 3);
                    }
                }
            }
            // rosace derrière le lanceur
            if (m > 0.4) {
                double rm = (m - 0.4) / 0.6;
                Vec3 rose = c.subtract(fwd.scale(3.2)).add(0, 4.6, 0);
                for (int k = 0; k < 28; k++) {
                    double a = Math.PI * 2 * k / 28 + age * 0.05;
                    glow(rose.add(side.scale(Math.cos(a) * 1.6 * rm)).add(0, Math.sin(a) * 1.6 * rm, 0), sky, 0.28f, 0.95f * fade, 3);
                }
                for (int k = 0; k < 8; k++) {
                    double a = Math.PI * 2 * k / 8 - age * 0.05;
                    for (double d = 0.3; d < 1.5 * rm; d += 0.35)
                        glow(rose.add(side.scale(Math.cos(a) * d)).add(0, Math.sin(a) * d, 0), gold, 0.24f, 0.95f * fade, 3);
                }
                glow(rose, white, (float) (1.1 * rm), 0.85f * fade, 3);
                glow(rose, sky, (float) (2.2 * rm), 0.3f * fade, 3);
            }
            // flèche et lumière qui tombe
            if (m >= 1) {
                Vec3 top = c.add(0, H + 2.2, 0);
                for (double y = 0; y < 2.4; y += 0.25) glow(c.add(0, H + y, 0), white, (float) (0.36 - y * 0.1), 0.95f * fade, 3);
                glow(top, white, 0.5f, 0.9f * fade, 3);
                for (int k = 0; k < n(3); k++) spark(c.add(side.scale((rnd.nextDouble() - 0.5) * 5)).add(fwd.scale((rnd.nextDouble() - 0.5) * 5)).add(0, H, 0),
                        0xFFF6C8, 0.16f, 30, 0, -0.08, 0);
            }
        }

        boolean laserDivin() {
            Entity e = level.getEntity(casterId);
            if (e == null) return age < 80;
            Vec3 c = e.position();
            Vec3 fwd = new Vec3(dir.x, 0, dir.z);
            if (fwd.lengthSqr() < 1.0E-4) fwd = new Vec3(1, 0, 0);
            fwd = fwd.normalize();
            Vec3 side = fwd.cross(new Vec3(0, 1, 0)).normalize();
            int start = 16, stop = start + 62;
            double m = Math.min(1.0, age / (double) start);
            float fade = age > stop - 6 ? Math.max(0f, (stop + 4 - age) / 10f) : 1f;
            if (age == 0) storm("lumino_laser_charge", c.add(0, 2, 0));
            if (age % 2 == 0 && age < stop + 4) cathedrale(c, fwd, side, m, fade);
            if (age >= start && age < stop) {
                Vec3 eye = e.getEyePosition();
                Vec3 look = e.getLookAngle();
                Vec3 tip = eye.add(look.scale(24));
                var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, tip,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, e));
                if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) tip = hit.getLocation();
                Vec3 from = eye.add(look.scale(0.7)).add(0, -0.25, 0);
                Vec3 rose = c.subtract(fwd.scale(3.2)).add(0, 4.6, 0);
                beam(from, tip, 1f);
                if (age % 2 == 0) beam(rose, tip, 0.6f);
                burst(tip, n(10), 0xFFFFFF, 0.3f, 0.15);
                if (age % 3 == 0) storm("lumino_laser_hit", tip);
                for (int k = 0; k < n(3); k++) spark(tip.add(jitter(0.8)), 0xFFF6C8, 0.15f, 18, 0, 0.05, 0);
                if (age == start) vanilla(ParticleTypes.FLASH, from, 1, 0);
            }
            if (age >= 8 && age < stop && age % 2 == 0) sparkRain(e.position(), 4.0, 0xFFF0B0, 8);
            return age < stop + 6;
        }

        void beam(Vec3 from, Vec3 tip, float scale) {
            double len = from.distanceTo(tip);
            Vec3 d = tip.subtract(from).normalize();
            Vec3 r = d.cross(new Vec3(0, 1, 0));
            if (r.lengthSqr() < 1.0E-4) r = new Vec3(1, 0, 0);
            r = r.normalize();
            Vec3 u2 = r.cross(d).normalize();
            float pulse = (1f + 0.25f * (float) Math.sin(age * 0.9)) * scale;
            for (double k = 0; k < len; k += 0.5) {
                Vec3 pt = from.add(d.scale(k));
                glow(pt, 0xFFFFFF, 0.2f * pulse, 1f, 2);
                glow(pt, 0xFFE38A, 0.5f * pulse, 0.5f, 2);
                double a = k * 1.6 - age * 0.8;
                if (scale >= 1) glow(pt.add(r.scale(Math.cos(a) * 0.35)).add(u2.scale(Math.sin(a) * 0.35)), 0x8FF0FF, 0.13f, 0.9f, 4);
            }
            if (scale >= 1) ring2(from, d, r, u2, 0.45 + 0.1 * Math.sin(age * 0.5), 18, 0xFFE38A);
        }

        /** Pluie d'étincelles qui tombent autour d'un point. */
        void sparkRain(Vec3 c, double radius, int rgb, double height) {
            for (int k = 0; k < n(3); k++) {
                Vec3 p = c.add((rnd.nextDouble() - 0.5) * radius * 2, height * (0.7 + rnd.nextDouble() * 0.3), (rnd.nextDouble() - 0.5) * radius * 2);
                brush("fx_star", p, rgb, 0.22f, 1f, 26, 0, -0.35, 0, 0, -4f, 0.3f, 0);
            }
        }

        /** Geyser qui jaillit du sol et retombe. */
        void geyser(Vec3 c, int rgb, int hot) {
            brush("fx_jet", c.add(0, 0.2, 0), rgb, 0.3f, 0.95f, 26, 0, 0.75, 0, 0, -14f, 0.2f, 0.32);
            brush("fx_jet_sparks", c.add(0, 0.2, 0), hot, 0.2f, 1f, 22, 0, 0.9, 0, 0, -14f, 0.2f, 0.28);
        }

        /** Cercle runique qui tourne au sol : anneaux, glyphes et rayons. */
        void runeCircle(Vec3 c, double r, int main, int accent, double app) {
            double rr = r * app;
            ring(c, rr, n(70), main, 0.24f, 0);
            ring(c.add(0, 0.02, 0), rr * 0.62, n(46), accent, 0.2f, 0);
            for (int k = 0; k < 12; k++) {
                double a = Math.PI * 2 * k / 12 + age * 0.04;
                Vec3 gpt = c.add(Math.cos(a) * rr, 0.03, Math.sin(a) * rr);
                Vec3 t = new Vec3(-Math.sin(a), 0, Math.cos(a));
                for (int m = -1; m <= 1; m++) glow(gpt.add(t.scale(m * 0.14)), accent, 0.16f, 0.95f, 3);
                if (k % 2 == 0) for (double q = 0.62; q < 1; q += 0.1) glow(c.add(Math.cos(a) * rr * q, 0.03, Math.sin(a) * rr * q), main, 0.12f, 0.9f, 3);
            }
        }

        void ring2(Vec3 c, Vec3 axis, Vec3 a, Vec3 b, double r, int pts, int rgb) {
            for (int i = 0; i < pts; i++) {
                double t = Math.PI * 2 * i / pts + age * 0.2;
                glow(c.add(a.scale(Math.cos(t) * r)).add(b.scale(Math.sin(t) * r)), rgb, 0.12f, 0.9f, 3);
            }
        }

        // ------------------------------------------------------------------ primitives (tout passe par ParticleStorm)

        void storm(String name, Vec3 pos) {
            StormEmitters.spawn(name, pos);
        }

        /** Variables Molang communes à tous les pinceaux. */
        static String vars(int rgb, float size, float alpha, int lifeTicks, double vx, double vy, double vz,
                           double radius, float gravity, float drag, double spread) {
            double sp = Math.sqrt(vx * vx + vy * vy + vz * vz);
            double dx = sp > 1.0E-6 ? vx / sp : 0, dy = sp > 1.0E-6 ? vy / sp : 1, dz = sp > 1.0E-6 ? vz / sp : 0;
            return String.format(java.util.Locale.ROOT,
                    "variable.cr=%.3f;variable.cg=%.3f;variable.cb=%.3f;variable.al=%.3f;variable.sz=%.3f;variable.lf=%.3f;"
                            + "variable.sp=%.3f;variable.dx=%.3f;variable.dy=%.3f;variable.dz=%.3f;variable.r=%.3f;"
                            + "variable.gy=%.3f;variable.dr=%.3f;variable.spr=%.3f;",
                    ((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, alpha, size,
                    Math.max(1, lifeTicks) / 20f, sp * 20, dx, dy, dz, radius, gravity, drag, spread);
        }

        void brush(String name, Vec3 p, int rgb, float size, float alpha, int life, double vx, double vy, double vz,
                   double radius, float gravity, float drag, double spread) {
            StormEmitters.spawn(name, p, vars(rgb, size, alpha, life, vx, vy, vz, radius, gravity, drag, spread));
        }

        void glow(Vec3 p, int rgb, float size, float alpha, int life) {
            glow(p, rgb, size, alpha, life, 0, 0, 0);
        }

        void glow(Vec3 p, int rgb, float size, float alpha, int life, double vx, double vy, double vz) {
            brush(size >= 0.5f ? "fx_core" : "fx_glow", p, rgb, size * 0.7f, alpha, life, vx, vy, vz, 0, 0, 1.2f, 0);
        }

        void spark(Vec3 p, int rgb, float scale, int life, double vx, double vy, double vz) {
            brush("fx_star", p, rgb, scale * 1.6f, 1f, life, vx, vy, vz, 0, 0, 0.6f, 0);
        }

        /** Remplace les anciennes particules Minecraft par des pinceaux ParticleStorm équivalents. */
        void vanilla(Object type, Vec3 c, int count, double spread) {
            if (count <= 0) return;
            double r = Math.max(0.2, spread);
            if (type == ParticleTypes.FLASH) brush("fx_flash", c, 0xFFFFFF, 2.2f, 1f, 5, 0, 0, 0, 0, 0, 0, 0);
            else if (type == ParticleTypes.SONIC_BOOM) {
                brush("fx_shock", c, 0xFFFFFF, 3.5f, 0.9f, 10, 0, 0, 0, 0, 0, 0, 0);
                brush("fx_ring_big", c, 0xDDEEFF, 0.25f, 0.9f, 12, 0, 0, 0, 0.4, 0, 3f, 0);
            }
            else if (type == ParticleTypes.FLAME || type == ParticleTypes.SMALL_FLAME || type == ParticleTypes.LAVA)
                brush("fx_embers", c, 0xFF7A1A, 0.22f, 0.95f, 16, 0, 0.08, 0, r, 1.2f, 1.5f, 0);
            else if (type == ParticleTypes.SOUL_FIRE_FLAME)
                brush("fx_embers", c, 0x5AB8FF, 0.22f, 0.95f, 16, 0, 0.08, 0, r, 1.2f, 1.5f, 0);
            else if (type == ParticleTypes.SNOWFLAKE)
                brush("fx_snow", c, 0xE6F6FF, 0.18f, 0.95f, 30, 0, 0.02, 0, r, -0.6f, 2f, 0);
            else if (type == ParticleTypes.ELECTRIC_SPARK)
                brush("fx_sparks", c, 0xFFFFFF, 0.16f, 1f, 8, 0, 0.25, 0, 0.1, 0, 3f, 0);
            else if (type == ParticleTypes.CLOUD || type == ParticleTypes.LARGE_SMOKE)
                brush("fx_smoke", c, 0x8A8494, 0.6f, 0.8f, 30, 0, 0.03, 0, r, 0.3f, 1.5f, 0);
            else if (type == ParticleTypes.DAMAGE_INDICATOR || type == ParticleTypes.CRIMSON_SPORE)
                brush("fx_embers", c, 0xC0102A, 0.2f, 0.95f, 18, 0, 0.05, 0, r, 0.4f, 1.5f, 0);
            else if (type == ParticleTypes.HEART)
                brush("fx_star", c.add(0, 0.3, 0), 0xFF7090, 0.35f, 1f, 16, 0, 0.04, 0, 0, 0, 0.5f, 0);
            else if (type == ParticleTypes.SWEEP_ATTACK)
                brush("fx_shock", c, 0xFFFFFF, 1.6f, 0.9f, 6, 0, 0, 0, 0, 0, 0, 0);
            else if (type == ParticleTypes.REVERSE_PORTAL)
                brush("fx_vortex", c, 0x9A5CFF, 0.18f, 0.95f, 14, 0, 0.1, 0, r * 1.5, 0, 1f, 0);
            else brush("fx_burst_small", c, 0xFFFFFF, 0.15f, 0.9f, 10, 0, 0.1, 0, 0.1, 0, 2f, 0);
        }

        Vec3 jitter(double r) {
            return new Vec3(rnd.nextGaussian() * r * 0.5, rnd.nextGaussian() * r * 0.5, rnd.nextGaussian() * r * 0.5);
        }

        /** Petite gerbe autour d'un point (projectiles). */
        void burst(Vec3 c, int count, int rgb, float size, double speed) {
            brush(count > 20 ? "fx_burst" : "fx_burst_small", c, rgb, size * 0.8f, 0.95f, 10, 0, speed, 0, 0.05, 0, 2f, 0);
        }

        /** Explosion sphérique. */
        void sphereBurst(Vec3 c, int count, int rgb, float size, double speed) {
            brush(count > 60 ? "fx_burst_big" : "fx_burst", c, rgb, size * 0.85f, 0.95f, 18, 0, speed, 0, 0.1, 0, 1.6f, 0);
            brush("fx_sparks", c, 0xFFFFFF, size * 0.6f, 1f, 12, 0, speed * 1.4, 0, 0.1, -0.5f, 1.2f, 0);
        }

        void rise(Vec3 p, int rgb, float size, double speed) {
            glow(p, rgb, size, 0.85f, 20, rnd.nextGaussian() * 0.01, speed, rnd.nextGaussian() * 0.01);
        }

        /** Anneau horizontal (un seul émetteur). */
        void ring(Vec3 c, double r, int points, int rgb, float size, double upSpeed) {
            if (r <= 0.05) return;
            brush(r > 6 || points > 80 ? "fx_ring_big" : "fx_ring", c, rgb, size * 0.75f, 0.95f, 6,
                    0, Math.max(0.001, upSpeed), 0, r, (float) (upSpeed * 20), 2f, 0);
        }

        /** Coquille sphérique (un seul émetteur). */
        void fibSphere(Vec3 c, double r, int points, int rgb, float size) {
            if (r <= 0.05) return;
            brush("fx_shell", c, rgb, size * 0.75f, 0.95f, 5, 0, 0.001, 0, r, 0, 0, 0);
        }

        /** Jet en cône (souffles, rayons de particules). */
        void jet(Vec3 from, Vec3 dirV, double speed, double spread, int rgb, float size, int life, boolean sparks) {
            brush(sparks ? "fx_jet_sparks" : "fx_jet", from, rgb, size, 0.9f, life,
                    dirV.x * speed, dirV.y * speed, dirV.z * speed, 0, 0, 1.2f, spread);
        }

        void lightning(Vec3 a, Vec3 b, int core, int halo) {
            Vec3 prev = a;
            int segs = 10;
            for (int i = 1; i <= segs; i++) {
                Vec3 next = a.lerp(b, i / (double) segs);
                if (i < segs) next = next.add(jitter(0.9));
                double len = prev.distanceTo(next);
                for (double d = 0; d < len; d += 0.45) {
                    Vec3 p = prev.lerp(next, d / len);
                    brush("fx_core", p, core, 0.12f, 1f, 3, 0, 0, 0, 0, 0, 0, 0);
                    brush("fx_glow", p, halo, 0.35f, 0.5f, 4, 0, 0, 0, 0, 0, 0, 0);
                }
                prev = next;
            }
            brush("fx_sparks", b, core, 0.14f, 1f, 8, 0, 0.3, 0, 0.1, 0, 2f, 0);
        }
    }
}
