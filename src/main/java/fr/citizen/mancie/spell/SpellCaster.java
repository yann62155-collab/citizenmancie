package fr.citizen.mancie.spell;

import fr.citizen.mancie.network.ModNetwork;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lancement des sorts, toujours côté serveur.
 * Aucun sort ne pose de feu sur les blocs (pas de risque pour les villes en bois).
 */
public final class SpellCaster {
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.55f, 0.02f, 0.05f), 1.2f);
    private static final Map<UUID, Map<String, Integer>> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, BeamAnimation> BEAM_ANIMATIONS = new HashMap<>();
    /** Puissance du sort en cours de lancement (niveau du sort), 1 en dehors d'un lancement. */
    private static float power = 1f;
    /** Cibles touchées par le sort en cours : servent à l'entraîner. */
    private static final java.util.Set<UUID> TOUCHED = new java.util.HashSet<>();
    private static final Map<UUID, VisualAnimation> VISUAL_ANIMATIONS = new HashMap<>();

    private static final class VisualAnimation {
        final ServerLevel level;
        final String spellId;
        final Vec3 origin;
        final Vec3 direction;
        int age;
        VisualAnimation(ServerLevel level, String spellId, Vec3 origin, Vec3 direction) {
            this.level = level; this.spellId = spellId; this.origin = origin; this.direction = direction;
        }
    }

    /** Déclenche une séquence visuelle dédiée à chaque sort, sans modifier ses dégâts ni son coût. */
    private static void startVisualAnimation(ServerPlayer p, Spell spell) {
        VISUAL_ANIMATIONS.put(p.getUUID(), new VisualAnimation(level(p), spell.id(),
                p.position().add(0, 0.15, 0), p.getLookAngle()));
        Vec3 visualOrigin = spell == Spell.PIQUE_NOCTURNE
                ? DIVE_START.getOrDefault(p.getUUID(), p.position().add(0, 0.15, 0))
                : p.position().add(0, 0.15, 0);
        Vec3 look = p.getLookAngle();
        double reach = switch (spell) {
            case TRAIT_DE_FEU -> 20;
            case LAME_DE_SANG -> 16;
            case DRAIN_DE_SANG, SOUFFLE_DRAGON_BLANC, SOUFFLE_DRAGON_NOIR -> 12;
            case TIR_PLASMA, SALVE_PLASMA, COMETE_DE_FEU -> 32;
            case LUNE_DE_SANG, LASER_DIVIN -> 24;
            default -> 0;
        };
        Vec3 end = spell == Spell.PIQUE_NOCTURNE ? p.position().add(0, 0.15, 0)
                : reach > 0 ? raycast(p, reach).end() : visualOrigin;
        int lv = p.getData(ModAttachments.DATA).level(spell);
        // envoi uniquement aux joueurs qui ont le mod (joueurs console / anciennes versions exclus)
        SpellVisualPayload payload = new SpellVisualPayload(visualOrigin.x, visualOrigin.y, visualOrigin.z,
                look.x, look.y, look.z, end.x, end.y, end.z, p.getId(), lv, spell.id());
        for (ServerPlayer viewer : level(p).players()) {
            if (viewer.distanceToSqr(visualOrigin) > 64.0 * 64.0) continue;
            if (!viewer.connection.hasChannel(SpellVisualPayload.TYPE)) continue;
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(viewer, payload);
        }
    }

    private static void tickVisualAnimation(ServerPlayer p) {
        VisualAnimation a = VISUAL_ANIMATIONS.get(p.getUUID());
        if (a == null) return;
        a.age++;
        if (a.age > 14 || a.level != p.serverLevel()) {
            VISUAL_ANIMATIONS.remove(p.getUUID());
            return;
        }
        double t = a.age / 14.0;
        Vec3 center = a.origin;
        ServerLevel lvl = a.level;
        ParticleOptions main;
        ParticleOptions accent;
        switch (a.spellId) {
            case "trait_de_feu", "embrasement", "peau_de_braise" -> {
                main = ParticleTypes.FLAME; accent = ParticleTypes.SOUL_FIRE_FLAME;
            }
            case "lumiere_guerisseuse", "eblouissement", "revelation" -> {
                main = ParticleTypes.END_ROD; accent = ParticleTypes.GLOW;
            }
            case "drain_de_sang", "lame_de_sang", "pacte_de_sang" -> {
                main = BLOOD; accent = ParticleTypes.CRIMSON_SPORE;
            }
            case "souffle_dragon_blanc", "rugissement_dragon_blanc", "ailes_dragon_blanc" -> {
                main = ParticleTypes.SNOWFLAKE; accent = BLUE_EMBER;
            }
            case "tir_plasma", "pique_nocturne", "salve_plasma" -> {
                main = ParticleTypes.REVERSE_PORTAL; accent = PLASMA;
            }
            default -> {
                main = ParticleTypes.ELECTRIC_SPARK; accent = RED_EMBER;
            }
        }

        // Sceau magique à plusieurs anneaux : contour, anneau intérieur et marques runiques.
        double radius = 0.45 + t * 2.65;
        double inner = radius * 0.62;
        for (int i = 0; i < 72; i++) {
            double angle = Math.PI * 2 * i / 72.0;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            Fallback.send(lvl, main, x, center.y + 0.06, z, 1, 0, 0.012, 0, 0);
            if (i % 2 == 0) {
                double ix = center.x + Math.cos(-angle - a.age * 0.035) * inner;
                double iz = center.z + Math.sin(-angle - a.age * 0.035) * inner;
                Fallback.send(lvl, accent, ix, center.y + 0.075, iz, 1, 0, 0.01, 0, 0);
            }
        }
        // Douze sceaux lumineux disposés comme des glyphes autour du cercle.
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2 * i / 12.0 + a.age * 0.018;
            double gx = center.x + Math.cos(angle) * radius;
            double gz = center.z + Math.sin(angle) * radius;
            double tx = -Math.sin(angle), tz = Math.cos(angle);
            for (int mark = -1; mark <= 1; mark++) {
                double offset = mark * 0.105;
                Fallback.send(lvl, accent, gx + tx * offset, center.y + 0.09, gz + tz * offset,
                        1, 0, 0.012, 0, 0);
            }
            // Un rayon relie chaque glyphe à l'anneau intérieur.
            if (i % 2 == 0) {
                Vec3 spoke = new Vec3(-Math.cos(angle), 0, -Math.sin(angle));
                Vec3 point = new Vec3(gx, center.y + 0.08, gz);
                for (int s = 1; s <= 4; s++) {
                    Vec3 mark = point.add(spoke.scale(radius * 0.38 * s / 4.0));
                    Fallback.send(lvl, main, mark.x, mark.y, mark.z, 1, 0, 0, 0, 0);
                }
            }
        }

        // Colonne/spirale d'énergie autour du joueur pendant l'incantation.
        for (int i = 0; i < 5; i++) {
            double angle = a.age * 0.48 + i * (Math.PI * 2 / 5.0);
            double y = 0.25 + ((a.age * 0.19 + i * 0.28) % 1.8);
            double x = center.x + Math.cos(angle) * (0.45 + y * 0.12);
            double z = center.z + Math.sin(angle) * (0.45 + y * 0.12);
            Fallback.send(lvl, i % 2 == 0 ? main : accent, x, center.y + y, z, 1, 0.015, 0.025, 0.015, 0.005);
        }

        // Les souffles projettent une vague animée vers l'avant ; les autres sorts
        // terminent par une impulsion lumineuse autour du lanceur.
        if (a.spellId.startsWith("souffle_dragon_")) {
            for (int i = 0; i < 7; i++) {
                double d = 0.8 + t * 8.5 + i * 0.22;
                double spread = 0.12 + d * 0.095;
                Vec3 pos = center.add(0, 1.0, 0).add(a.direction.scale(d));
                double side = Math.sin(a.age * 0.8 + i) * spread;
                pos = pos.add(-a.direction.z * side, Math.cos(a.age + i) * spread * 0.45, a.direction.x * side);
                Fallback.send(lvl, i % 3 == 0 ? accent : main, pos.x, pos.y, pos.z, 2, spread * 0.12, spread * 0.12, spread * 0.12, 0.01);
            }
        }
        // Signature dédiée à chaque sort : géométrie et mouvement propres, pas un simple halo générique.
        switch (a.spellId) {
            case "embrasement" -> {
                // Anneau d'explosion qui s'étend au sol, avec gerbes verticales.
                double wave = 0.6 + t * 5.2;
                for (int i = 0; i < 64; i++) {
                    double ang = Math.PI * 2 * i / 64.0;
                    double x = center.x + Math.cos(ang) * wave;
                    double z = center.z + Math.sin(ang) * wave;
                    Fallback.send(lvl, ParticleTypes.FLAME, x, center.y + 0.12, z, 2, 0.04, 0.16, 0.04, 0.025);
                    if (i % 4 == 0) Fallback.send(lvl, ParticleTypes.LAVA, x, center.y + 0.35, z, 1, 0, 0.22, 0, 0.01);
                }
            }
            case "peau_de_braise" -> {
                // Armure de braises en trois anneaux verticaux autour du corps.
                for (int i = 0; i < 30; i++) {
                    double ang = i * Math.PI * 2 / 30.0 + a.age * 0.2;
                    double y = 0.2 + (i % 10) * 0.19;
                    double r = 0.72 + 0.12 * Math.sin(a.age * 0.3 + i);
                    Fallback.send(lvl, ParticleTypes.SOUL_FIRE_FLAME, center.x + Math.cos(ang) * r,
                            center.y + y, center.z + Math.sin(ang) * r, 1, 0, 0.025, 0, 0.006);
                }
            }
            case "lumiere_guerisseuse" -> {
                // Pluie d'étoiles dorées et croix de soin au-dessus du lanceur.
                for (int i = 0; i < 16; i++) {
                    double ang = i * Math.PI * 2 / 16.0 + a.age * 0.08;
                    double r = 0.5 + (i % 4) * 0.35;
                    Fallback.send(lvl, ParticleTypes.END_ROD, center.x + Math.cos(ang) * r,
                            center.y + 1.1 + (i % 3) * 0.28, center.z + Math.sin(ang) * r,
                            1, 0, 0.025, 0, 0.005);
                }
                if (a.age % 3 == 0) Fallback.send(lvl, ParticleTypes.HEART, center.x, center.y + 1.8, center.z, 1, 0, 0, 0, 0);
            }
            case "eblouissement" -> {
                // Flash central et couronne d'éclats rayonnants.
                for (int i = 0; i < 32; i++) {
                    double ang = Math.PI * 2 * i / 32.0;
                    double r = 0.4 + t * 4.8;
                    Vec3 ray = center.add(Math.cos(ang) * r, 1.0 + Math.sin(ang * 3 + a.age) * 0.25,
                            Math.sin(ang) * r);
                    Fallback.send(lvl, ParticleTypes.FIREWORK, ray.x, ray.y, ray.z, 1, 0, 0, 0, 0);
                }
            }
            case "revelation" -> {
                // Anneaux de détection concentriques, avec scintillements au niveau des entités révélées.
                for (int i = 0; i < 40; i++) {
                    double ang = Math.PI * 2 * i / 40.0;
                    double r = 1.0 + t * 11.0;
                    Fallback.send(lvl, ParticleTypes.GLOW, center.x + Math.cos(ang) * r,
                            center.y + 0.1, center.z + Math.sin(ang) * r, 1, 0, 0.02, 0, 0);
                }
            }
            case "pacte_de_sang" -> {
                // Trois anneaux rouges tournants, avec particules qui remontent comme une offrande.
                for (int ring = 0; ring < 3; ring++) {
                    double r = 0.8 + ring * 0.72;
                    for (int i = 0; i < 24; i++) {
                        double ang = Math.PI * 2 * i / 24.0 + a.age * (ring % 2 == 0 ? 0.12 : -0.1);
                        Fallback.send(lvl, BLOOD, center.x + Math.cos(ang) * r,
                                center.y + 0.12 + ring * 0.24, center.z + Math.sin(ang) * r, 1, 0, 0, 0, 0);
                    }
                }
            }
            case "ailes_dragon_blanc", "ailes_dragon_noir" -> {
                // Deux arcs symétriques évoquant l'ouverture des ailes dans le dos.
                boolean white = a.spellId.endsWith("blanc");
                for (int side : new int[]{-1, 1}) {
                    for (int i = 0; i <= 18; i++) {
                        double q = i / 18.0;
                        double x = side * (0.25 + q * 3.2);
                        double y = 0.7 + Math.sin(q * Math.PI) * (white ? 1.7 : 2.0);
                        double z = -0.35 - q * 0.8;
                        Vec3 wing = center.add(x, y, z);
                        ParticleOptions feather = white ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK;
                        Fallback.send(lvl, feather, wing.x, wing.y, wing.z, 2, 0.025, 0.025, 0.025, 0.006);
                        if (i % 3 == 0) Fallback.send(lvl, white ? BLUE_EMBER : RED_EMBER,
                                wing.x, wing.y, wing.z, 1, 0, 0, 0, 0);
                    }
                }
            }
            case "rugissement_dragon_blanc", "rugissement_dragon_noir" -> {
                // Onde de choc horizontale qui s'élargit autour du dragon.
                boolean white = a.spellId.endsWith("blanc");
                double wave = 0.5 + t * 8.0;
                for (int i = 0; i < 56; i++) {
                    double ang = Math.PI * 2 * i / 56.0;
                    double x = center.x + Math.cos(ang) * wave;
                    double z = center.z + Math.sin(ang) * wave;
                    Fallback.send(lvl, white ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK,
                            x, center.y + 0.18, z, 1, 0, 0.05, 0, 0.005);
                }
            }
            case "drain_de_sang", "lame_de_sang" -> {
                // Pulsations écarlates autour de la ligne de visée.
                Vec3 end = center.add(a.direction.scale(a.spellId.equals("drain_de_sang") ? 8.0 : 11.0));
                for (int i = 0; i < 9; i++) {
                    double q = (i + (a.age % 3) * 0.33) / 9.0;
                    Vec3 pnt = center.add(0, 1.0, 0).lerp(end.add(0, 1.0, 0), q);
                    Fallback.send(lvl, BLOOD, pnt.x, pnt.y, pnt.z, 2, 0.04, 0.04, 0.04, 0.01);
                }
            }
            default -> { }
        }

        // Les écoles primordiales reçoivent une signature plus spectaculaire.
        if (a.spellId.contains("dragon_noir")) {
            for (int bolt = 0; bolt < 5; bolt++) {
                double angle = bolt * Math.PI * 2 / 5.0 + a.age * 0.31;
                double r = 0.7 + t * 2.1;
                Vec3 from = center.add(Math.cos(angle) * r, 0.25, Math.sin(angle) * r);
                Vec3 to = center.add(Math.cos(angle + 0.42) * (r + 0.8), 1.5 + (bolt % 2) * 0.45,
                        Math.sin(angle + 0.42) * (r + 0.8));
                for (int step = 0; step < 7; step++) {
                    double q = step / 6.0;
                    Vec3 pnt = from.lerp(to, q).add(0, Math.sin(q * Math.PI * 5 + a.age) * 0.12, 0);
                    Fallback.send(lvl, ParticleTypes.ELECTRIC_SPARK, pnt.x, pnt.y, pnt.z, 1, 0, 0, 0, 0);
                }
            }
        } else if (a.spellId.contains("dragon_blanc")) {
            for (int flake = 0; flake < 18; flake++) {
                double angle = flake * 2.399 + a.age * 0.12;
                double r = 0.35 + (flake % 6) * 0.36;
                Fallback.send(lvl, ParticleTypes.SNOWFLAKE, center.x + Math.cos(angle) * r,
                        center.y + 0.25 + (flake % 4) * 0.38, center.z + Math.sin(angle) * r,
                        1, 0.015, 0.025, 0.015, 0.005);
            }
        }

        if (a.age == 14) {
            Fallback.send(lvl, accent, center.x, center.y + 1, center.z, 48, 0.9, 1.0, 0.9, 0.08);
            Fallback.send(lvl, main, center.x, center.y + 0.15, center.z, 36, 1.3, 0.08, 1.3, 0.035);
            Fallback.send(lvl, ParticleTypes.FLASH, center.x, center.y + 1.0, center.z, 1, 0, 0, 0, 0);
        }
    }

    private static final class BeamAnimation {
        final ServerLevel level;
        final Vec3 start;
        final Vec3 end;
        final LivingEntity target;
        final ParticleOptions particle;
        final float damage;
        final boolean burn;
        final boolean healCaster;
        int age;

        BeamAnimation(ServerLevel level, Vec3 start, Vec3 end, LivingEntity target,
                      ParticleOptions particle, float damage, boolean burn, boolean healCaster) {
            this.level = level;
            this.start = start;
            this.end = end;
            this.target = target;
            this.particle = particle;
            this.damage = damage;
            this.burn = burn;
            this.healCaster = healCaster;
        }
    }

    /** Animations progressives des rayons et des effets de chaque sort. */
    public static void tick(ServerPlayer player) {
        BeamAnimation animation = BEAM_ANIMATIONS.get(player.getUUID());
        if (animation != null) {
            animation.age++;
            double progress = Math.min(1.0, animation.age / 7.0);
            Vec3 delta = animation.end.subtract(animation.start);
            double previous = (animation.age - 1) / 7.0;
            for (double t = previous; t <= progress; t += 0.035) {
                Vec3 pos = animation.start.add(delta.scale(t));
                Fallback.send(animation.level, animation.particle, pos.x, pos.y, pos.z, 2, 0.035, 0.035, 0.035, 0.01);
                if (animation.age >= 4) Fallback.send(animation.level, ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0.005);
            }
            if (animation.age >= 7) {
                BEAM_ANIMATIONS.remove(player.getUUID());
                Vec3 impact = animation.end;
                Fallback.send(animation.level, ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 1, 0, 0, 0, 0);
                Fallback.send(animation.level, ParticleTypes.CRIT, impact.x, impact.y, impact.z, 18, 0.35, 0.35, 0.35, 0.2);
                if (animation.target != null && animation.target.isAlive()) {
                    damage(player, animation.target, animation.damage);
                    if (animation.burn) animation.target.setRemainingFireTicks(Math.max(100, animation.target.getRemainingFireTicks()));
                    if (animation.healCaster) player.heal(animation.damage);
                }
            }
        }
        tickVisualAnimation(player);
        tickSalvo(player);
        tickTasks(player);
    }

    private static void animateBeam(ServerPlayer p, Hit hit, ParticleOptions particle,
                                    float damage, boolean burn, boolean healCaster) {
        touch(hit.target());
        damage = damage * power;
        BEAM_ANIMATIONS.put(p.getUUID(), new BeamAnimation(level(p), p.getEyePosition().add(p.getLookAngle().scale(0.35)),
                hit.end(), hit.target(), particle, damage, burn, healCaster));
    }

    private static void impactBurst(ServerPlayer p, Vec3 at, ParticleOptions core, double radius) {
        ServerLevel lvl = level(p);
        Fallback.send(lvl, core, at.x, at.y, at.z, 28, 0.35, 0.35, 0.35, 0.08);
        Fallback.send(lvl, ParticleTypes.CRIT, at.x, at.y, at.z, 16, 0.45, 0.45, 0.45, 0.18);
        for (double r : new double[]{radius * 0.45, radius * 0.72, radius}) ringAt(lvl, at, r, core);
    }

    private static void ringAt(ServerLevel lvl, Vec3 center, double radius, ParticleOptions particle) {
        for (int i = 0; i < 56; i++) {
            double a = Math.PI * 2 * i / 56.0;
            Fallback.send(lvl, particle, center.x + Math.cos(a) * radius, center.y + 0.12,
                    center.z + Math.sin(a) * radius, 1, 0, 0.025, 0, 0);
        }
    }

    private SpellCaster() {}

    public static void cast(ServerPlayer p, String spellId) {
        Spell s = Spell.byId(spellId);
        if (s == null || p.isSpectator() || !p.isAlive()) return;

        MancieData data = p.getData(ModAttachments.DATA);
        if (!data.has(s)) {
            bar(p, Component.literal("Tu ne maîtrises pas ce sort.").withColor(0xAA3333));
            return;
        }

        // Mancie primordiale : il faut être (toujours) Primodiau de la bonne faction
        FactionBridge.Status fs = FactionBridge.check(p, s.mancie());
        if (fs != FactionBridge.Status.OK) {
            bar(p, Component.literal(FactionBridge.message(fs, s.mancie())).withColor(0xAA3333));
            return;
        }

        int now = p.getServer().getTickCount();
        Map<String, Integer> cds = COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        Integer end = cds.get(s.id());
        if (end != null && end > now) {
            int sec = (int) Math.ceil((end - now) / 20.0);
            bar(p, Component.literal(s.displayName() + " se recharge… " + sec + " s").withColor(0x888888));
            return;
        }

        if (!ManaSystem.canPay(p, s)) {
            int have = (int) Math.floor(p.getData(ModAttachments.DATA).mana());
            bar(p, Component.literal("Pas assez de mana : " + have + " / " + s.manaCost()).withColor(0x5A8CFF));
            return;
        }

        if (s.healthCost() > 0 && !p.isCreative() && p.getHealth() <= s.healthCost() + 1) {
            bar(p, Component.literal("Ton sang est trop faible pour ce sort.").withColor(0xB0141E));
            return;
        }

        power = SpellLevels.power(p, s);
        if (s.mancie() == Mancie.FURIE_NOCTURNE && p.level().isNight()) power *= 1.25f;
        TOUCHED.clear();
        boolean ok;
        try {
        ok = switch (s) {
            case TRAIT_DE_FEU -> traitDeFeu(p);
            case EMBRASEMENT -> embrasement(p);
            case PEAU_DE_BRAISE -> peauDeBraise(p);
            case LUMIERE_GUERISSEUSE -> lumiereGuerisseuse(p);
            case EBLOUISSEMENT -> eblouissement(p);
            case REVELATION -> revelation(p);
            case DRAIN_DE_SANG -> drainDeSang(p);
            case LAME_DE_SANG -> lameDeSang(p);
            case PACTE_DE_SANG -> pacteDeSang(p);
            case SOUFFLE_DRAGON_BLANC -> souffle(p, true);
            case RUGISSEMENT_DRAGON_BLANC -> rugissement(p, true);
            case AILES_DRAGON_BLANC -> ailes(p, true);
            case SOUFFLE_DRAGON_NOIR -> souffle(p, false);
            case RUGISSEMENT_DRAGON_NOIR -> rugissement(p, false);
            case AILES_DRAGON_NOIR -> ailes(p, false);
            case TIR_PLASMA -> tirPlasma(p);
            case PIQUE_NOCTURNE -> piqueNocturne(p);
            case SALVE_PLASMA -> salvePlasma(p);
            case LUNE_DE_SANG -> luneDeSang(p);
            case COMETE_DE_FEU -> cometeDeFeu(p);
            case LASER_DIVIN -> laserDivin(p);
        };
        } finally {
            power = 1f;
        }
        if (!ok) return;

        int trained = TOUCHED.size();
        if (trained == 0 && (s == Spell.PEAU_DE_BRAISE || s == Spell.PACTE_DE_SANG || s == Spell.LUMIERE_GUERISSEUSE)) trained = 1;
        TOUCHED.clear();
        SpellLevels.train(p, s, trained);
        startVisualAnimation(p, s);

        if (s.healthCost() > 0 && !p.isCreative()) {
            p.setHealth(Math.max(1f, p.getHealth() - s.healthCost()));
            Fallback.send(level(p), BLOOD, p.getX(), p.getY() + 1, p.getZ(), 15, 0.3, 0.5, 0.3, 0);
        }

        ManaSystem.pay(p, s);

        int cd = cooldown(p, s);
        cds.put(s.id(), now + cd);
        ModNetwork.sendCooldown(p, s, cd);
        bar(p, Component.literal(s.mancie().symbol() + " " + s.displayName()).withColor(s.mancie().rgb()));
    }

    /**
     * Recharge du sort, réduite par la compétence Mana de Citizen Compétences (si le mod est installé) :
     * valeur écrite par ce mod dans les données du joueur, sans dépendance de compilation.
     */
    private static int cooldown(ServerPlayer p, Spell s) {
        double pct = p.getPersistentData().getCompound("citizencompetences").getDouble("reductionRecharge");
        pct = Math.max(0, Math.min(75, pct));
        return Math.max(1, (int) Math.round(s.cooldownTicks() * (1 - pct / 100.0)));
    }

    public static void clear(UUID id) {
        DIVE_START.remove(id);
        TASKS.remove(id);
        SALVOS.remove(id);
        SALVO_POWER.remove(id);
        COOLDOWNS.remove(id);
        BEAM_ANIMATIONS.remove(id);
        VISUAL_ANIMATIONS.remove(id);
    }

    // ------------------------------------------------------------------ Pyromancie

    private static boolean traitDeFeu(ServerPlayer p) {
        Hit hit = raycast(p, 20);
        ServerLevel lvl = level(p);
        ring(p, 1.15, ParticleTypes.FLAME);
        Fallback.send(lvl, ParticleTypes.SMOKE, p.getX(), p.getEyeY(), p.getZ(), 12, 0.18, 0.18, 0.18, 0.025);
        animateBeam(p, hit, ParticleTypes.FLAME, 7.5f, true, false);
        sound(p, SoundEvents.BLAZE_SHOOT, 0.9f);
        impactBurst(p, hit.end(), ParticleTypes.LAVA, 1.1);
        return true;
    }

    private static boolean embrasement(ServerPlayer p) {
        ServerLevel lvl = level(p);
        for (LivingEntity e : around(p, 5)) {
            damage(p, e, 4f);
            e.setRemainingFireTicks(120);
        }
        for (double r = 1; r <= 5; r += 0.8) ring(p, r, ParticleTypes.FLAME);
        Fallback.send(lvl, ParticleTypes.LAVA, p.getX(), p.getY() + 0.5, p.getZ(), 36, 2.5, 0.45, 2.5, 0.02);
        Fallback.send(lvl, ParticleTypes.SMOKE, p.getX(), p.getY() + 0.5, p.getZ(), 28, 2.2, 0.3, 2.2, 0.015);
        sound(p, SoundEvents.GENERIC_EXPLODE.value(), 0.85f);
        return true;
    }

    private static boolean peauDeBraise(ServerPlayer p) {
        p.addEffect(eff(MobEffects.FIRE_RESISTANCE, 900, 0));
        for (int i = 0; i < 3; i++) ring(p, 0.8 + i * 0.65, ParticleTypes.FLAME);
        Fallback.send(level(p), ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 1, p.getZ(), 55, 0.55, 0.9, 0.55, 0.035);
        Fallback.send(level(p), ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 10, 0.35, 0.6, 0.35, 0.02);
        sound(p, SoundEvents.BLAZE_AMBIENT, 1f);
        return true;
    }

    // ------------------------------------------------------------------ Luminomancie

    private static boolean lumiereGuerisseuse(ServerPlayer p) {
        p.heal(8f * power);
        List<Player> allies = p.level().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(5),
                o -> o != p && o.isAlive() && !o.isSpectator());
        for (Player o : allies) {
            o.heal(6f * power);
            touch(o);
            Fallback.send(level(p), ParticleTypes.HEART, o.getX(), o.getY() + 2, o.getZ(), 3, 0.3, 0.2, 0.3, 0);
        }
        for (double r = 1; r <= 5; r += 1.0) ring(p, r, ParticleTypes.END_ROD);
        Fallback.send(level(p), ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 36, 1.0, 1.1, 1.0, 0.04);
        Fallback.send(level(p), ParticleTypes.GLOW, p.getX(), p.getY() + 1, p.getZ(), 30, 0.8, 0.9, 0.8, 0.05);
        sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f);
        return true;
    }

    private static boolean eblouissement(ServerPlayer p) {
        for (LivingEntity e : around(p, 6)) {
            damage(p, e, 3f);
            e.addEffect(eff(MobEffects.BLINDNESS, 100, 0));
            e.addEffect(eff(MobEffects.GLOWING, 100, 0));
        }
        for (double r = 1; r <= 6; r += 1.0) ring(p, r, ParticleTypes.END_ROD);
        Fallback.send(level(p), ParticleTypes.FLASH, p.getX(), p.getEyeY(), p.getZ(), 1, 0, 0, 0, 0);
        Fallback.send(level(p), ParticleTypes.FIREWORK, p.getX(), p.getEyeY(), p.getZ(), 65, 0.8, 0.8, 0.8, 0.24);
        sound(p, SoundEvents.BEACON_ACTIVATE, 1.6f);
        return true;
    }

    private static boolean revelation(ServerPlayer p) {
        for (LivingEntity e : around(p, 24)) {
            e.addEffect(eff(MobEffects.GLOWING, 260, 0));
            touch(e);
        }
        p.addEffect(eff(MobEffects.NIGHT_VISION, 600, 0));
        for (double r = 2; r <= 12; r += 2) ring(p, r, ParticleTypes.GLOW);
        Fallback.send(level(p), ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 65, 2.0, 1.2, 2.0, 0.05);
        sound(p, SoundEvents.ENCHANTMENT_TABLE_USE, 1.2f);
        return true;
    }

    // ------------------------------------------------------------------ Hématomancie

    private static boolean drainDeSang(ServerPlayer p) {
        Hit hit = raycast(p, 12);
        if (hit.target() == null) {
            bar(p, Component.literal("Aucune cible à drainer.").withColor(0x888888));
            return false;
        }
        animateBeam(p, hit, BLOOD, 6f, false, true);
        Fallback.send(level(p), ParticleTypes.CRIMSON_SPORE, p.getX(), p.getEyeY(), p.getZ(), 24, 0.2, 0.2, 0.2, 0.025);
        impactBurst(p, hit.end(), BLOOD, 0.9);
        sound(p, SoundEvents.WARDEN_HEARTBEAT, 1.2f);
        return true;
    }

    private static boolean lameDeSang(ServerPlayer p) {
        Hit hit = raycast(p, 16);
        if (hit.target() == null) {
            bar(p, Component.literal("Aucune cible pour la lame.").withColor(0x888888));
            return false;
        }
        animateBeam(p, hit, BLOOD, 12f, false, false);
        for (double r = 0.35; r <= 1.4; r += 0.35) ringAt(level(p), hit.end(), r, BLOOD);
        Fallback.send(level(p), ParticleTypes.DAMAGE_INDICATOR, hit.end().x, hit.end().y, hit.end().z, 14, 0.35, 0.35, 0.35, 0.18);
        sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f);
        return true;
    }

    private static boolean pacteDeSang(ServerPlayer p) {
        p.addEffect(eff(MobEffects.DAMAGE_BOOST, 400, 1));
        p.addEffect(eff(MobEffects.MOVEMENT_SPEED, 400, 0));
        for (double r = 0.8; r <= 3.2; r += 0.8) ring(p, r, BLOOD);
        Fallback.send(level(p), ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY() + 1, p.getZ(), 75, 0.8, 1.0, 0.8, 0.04);
        Fallback.send(level(p), ParticleTypes.DAMAGE_INDICATOR, p.getX(), p.getY() + 1, p.getZ(), 20, 0.6, 0.7, 0.6, 0.12);
        sound(p, SoundEvents.WARDEN_HEARTBEAT, 0.6f);
        return true;
    }

    // ------------------------------------------------------------------ Mancies primordiales
    // blanc = Dragon Blanc des Dragonniers (glace + flammes bleues)
    // noir  = Dragon Noir des Chasseurs de dragon (foudre + flammes rouges)

    private static final DustParticleOptions BLUE_EMBER = new DustParticleOptions(new Vector3f(0.25f, 0.55f, 1.0f), 1.6f);
    private static final DustParticleOptions RED_EMBER = new DustParticleOptions(new Vector3f(0.85f, 0.05f, 0.05f), 1.6f);

    private static boolean souffle(ServerPlayer p, boolean blanc) {
        ServerLevel lvl = level(p);
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        double range = 12;

        // le souffle du dragon, en cône
        for (int i = 0; i < 90; i++) {
            double d = 1 + Math.pow(lvl.random.nextDouble(), 0.7) * range;
            double spread = 0.2 + d * 0.13;
            Vec3 pos = eye.add(dir.scale(d)).add((lvl.random.nextDouble() - 0.5) * spread * 2,
                    (lvl.random.nextDouble() - 0.5) * spread * 2, (lvl.random.nextDouble() - 0.5) * spread * 2);
            ParticleOptions type = blanc
                    ? (i % 4 == 0 ? ParticleTypes.SNOWFLAKE : i % 3 == 0 ? BLUE_EMBER : ParticleTypes.SOUL_FIRE_FLAME)
                    : (i % 4 == 0 ? ParticleTypes.ELECTRIC_SPARK : i % 3 == 0 ? RED_EMBER : ParticleTypes.FLAME);
            Fallback.send(lvl, type, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0.02);
        }

        LivingEntity first = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : around(p, range)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() < 0.01 || to.normalize().dot(dir) < 0.82 || !p.hasLineOfSight(e)) continue;
            damage(p, e, 10f);
            e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), 120));
            if (blanc) {
                e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + 120));
                e.addEffect(eff(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
            }
            double dist = to.lengthSqr();
            if (dist < best) { best = dist; first = e; }
        }

        if (!blanc && first != null) {
            // éclair du dragon de foudre (visuel uniquement : ne met pas le feu aux blocs)
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(lvl);
            if (bolt != null) {
                bolt.moveTo(first.getX(), first.getY(), first.getZ());
                bolt.setVisualOnly(true);
                lvl.addFreshEntity(bolt);
            }
            damage(p, first, 5f);
        }

        sound(p, SoundEvents.ENDER_DRAGON_SHOOT, blanc ? 1.3f : 0.8f);
        if (blanc) sound(p, SoundEvents.PLAYER_HURT_FREEZE, 0.7f);
        return true;
    }

    private static boolean rugissement(ServerPlayer p, boolean blanc) {
        for (LivingEntity e : around(p, 8)) {
            damage(p, e, 5f);
            e.knockback(1.9, p.getX() - e.getX(), p.getZ() - e.getZ());
            e.hurtMarked = true;
            if (blanc) {
                e.addEffect(eff(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
                e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + 60));
            } else {
                e.addEffect(eff(MobEffects.DARKNESS, 140, 0));
                e.addEffect(eff(MobEffects.WEAKNESS, 140, 1));
            }
        }
        for (double r = 1; r <= 8; r += 0.7) ring(p, r, blanc ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK);
        for (double r = 1; r <= 5; r += 0.8) ring(p, r, blanc ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME);
        Fallback.send(level(p), blanc ? BLUE_EMBER : RED_EMBER, p.getX(), p.getEyeY(), p.getZ(), 40, 1.2, 0.6, 1.2, 0.05);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.5f, blanc ? 1.2f : 0.7f);
        return true;
    }

    private static boolean ailes(ServerPlayer p, boolean blanc) {
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * 1.1, 1.35, look.z * 1.1);
        p.hurtMarked = true;
        p.addEffect(eff(MobEffects.SLOW_FALLING, 200, 0));

        // le battement d'ailes repousse tout autour
        for (LivingEntity e : around(p, 5)) {
            e.knockback(1.2, p.getX() - e.getX(), p.getZ() - e.getZ());
            e.hurtMarked = true;
            if (blanc) {
                damage(p, e, 5f);
                e.addEffect(eff(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
            } else {
                damage(p, e, 7f);
                e.addEffect(eff(MobEffects.WEAKNESS, 80, 0));
            }
        }
        ServerLevel lvl = level(p);
        for (double r = 1; r <= 5; r += 0.7) ring(p, r, blanc ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK);
        Fallback.send(lvl, ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 65, 1.8, 0.25, 1.8, 0.1);
        Fallback.send(lvl, blanc ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 75, 1.4, 1.0, 1.4, 0.08);
        Fallback.send(lvl, blanc ? BLUE_EMBER : RED_EMBER, p.getX(), p.getY() + 1.2, p.getZ(), 45, 0.8, 1.0, 0.8, 0.06);
        if (!blanc) {
            for (int i = 0; i < 2; i++) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(lvl);
                if (bolt == null) continue;
                double a = lvl.random.nextDouble() * Math.PI * 2;
                bolt.moveTo(p.getX() + Math.cos(a) * 4, p.getY(), p.getZ() + Math.sin(a) * 4);
                bolt.setVisualOnly(true);
                lvl.addFreshEntity(bolt);
            }
        }
        sound(p, SoundEvents.ENDER_DRAGON_FLAP, blanc ? 1.2f : 0.8f);
        return true;
    }

    // ------------------------------------------------------------------ Furie Nocturne

    private static final DustParticleOptions PLASMA = new DustParticleOptions(new Vector3f(0.55f, 0.3f, 1.0f), 1.8f);
    /** Départ du dernier piqué : l'effet visuel part de là et non du point d'arrivée. */
    private static final Map<UUID, Vec3> DIVE_START = new HashMap<>();
    /** Salves de plasma en cours : tirs restants et prochain tick de tir. */
    private static final Map<UUID, int[]> SALVOS = new HashMap<>();
    private static final Map<UUID, Float> SALVO_POWER = new HashMap<>();

    private static boolean tirPlasma(ServerPlayer p) {
        Hit hit = raycast(p, 32);
        plasmaLine(p, p.getEyePosition().add(0, -0.2, 0), hit.end());
        plasmaImpact(p, hit.end(), hit.target(), 7f, 3f, 3.0);
        sound(p, SoundEvents.ENDER_DRAGON_SHOOT, 1.6f);
        return true;
    }

    private static boolean piqueNocturne(ServerPlayer p) {
        Vec3 start = p.position();
        Vec3 look = p.getLookAngle();
        Vec3 eye = p.getEyePosition();
        BlockHitResult block = p.level().clip(new ClipContext(eye, eye.add(look.scale(10)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double dist = block.getType() == HitResult.Type.MISS ? 10 : Math.max(0, eye.distanceTo(block.getLocation()) - 0.8);
        Vec3 dest = start;
        for (double d = dist; d >= 0; d -= 0.5) {
            Vec3 cand = start.add(look.scale(d));
            if (p.level().noCollision(p, p.getBoundingBox().move(cand.subtract(start)))) {
                dest = cand;
                break;
            }
        }
        DIVE_START.put(p.getUUID(), start.add(0, 0.15, 0));
        Fallback.send(level(p), ParticleTypes.LARGE_SMOKE, start.x, start.y + 1, start.z, 30, 0.4, 0.6, 0.4, 0.02);
        p.teleportTo(dest.x, dest.y, dest.z);
        p.fallDistance = 0;
        p.addEffect(eff(MobEffects.INVISIBILITY, 40, 0));

        for (LivingEntity e : around(p, 4)) {
            damage(p, e, 6f);
            e.addEffect(eff(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            e.knockback(1.3, p.getX() - e.getX(), p.getZ() - e.getZ());
            e.hurtMarked = true;
        }
        ring(p, 4, ParticleTypes.REVERSE_PORTAL);
        Fallback.send(level(p), PLASMA, dest.x, dest.y + 0.5, dest.z, 40, 1.5, 0.3, 1.5, 0.05);
        p.level().playSound(null, dest.x, dest.y, dest.z, SoundEvents.PHANTOM_SWOOP, SoundSource.PLAYERS, 1.4f, 0.6f);
        p.level().playSound(null, dest.x, dest.y, dest.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.2f, 0.7f);
        return true;
    }

    private static boolean salvePlasma(ServerPlayer p) {
        SALVOS.put(p.getUUID(), new int[]{3, p.getServer().getTickCount()});
        SALVO_POWER.put(p.getUUID(), power);
        return true;
    }

    private static void tickSalvo(ServerPlayer p) {
        int[] s = SALVOS.get(p.getUUID());
        if (s == null) return;
        int now = p.getServer().getTickCount();
        if (now < s[1]) return;
        if (!p.isAlive()) {
            SALVOS.remove(p.getUUID());
            SALVO_POWER.remove(p.getUUID());
            return;
        }
        float saved = power;
        power = SALVO_POWER.getOrDefault(p.getUUID(), 1f);
        TOUCHED.clear();
        try {
            Hit hit = raycast(p, 32);
            plasmaLine(p, p.getEyePosition().add(0, -0.2, 0), hit.end());
            plasmaImpact(p, hit.end(), hit.target(), 4f, 4f, 3.0);
            sound(p, SoundEvents.ENDER_DRAGON_SHOOT, 1.8f - s[0] * 0.1f);
        } finally {
            power = saved;
        }
        SpellLevels.train(p, Spell.SALVE_PLASMA, TOUCHED.size());
        TOUCHED.clear();
        s[0]--;
        s[1] = now + 6;
        if (s[0] <= 0) {
            SALVOS.remove(p.getUUID());
            SALVO_POWER.remove(p.getUUID());
        }
    }

    private static void plasmaLine(ServerPlayer p, Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        double len = delta.length();
        if (len < 0.01) return;
        Vec3 step = delta.normalize().scale(0.5);
        Vec3 pos = from;
        for (double d = 0; d < len; d += 0.5) {
            Fallback.send(level(p), PLASMA, pos.x, pos.y, pos.z, 1, 0.03, 0.03, 0.03, 0);
            pos = pos.add(step);
        }
    }

    /** Explosion de plasma sans dégât aux blocs. */
    private static void plasmaImpact(ServerPlayer p, Vec3 at, LivingEntity direct, float directDmg, float splash, double radius) {
        if (direct != null) damage(p, direct, directDmg);
        AABB box = new AABB(at, at).inflate(radius);
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != p && e != direct && e.isAlive() && !e.isSpectator() && e.distanceToSqr(at) <= radius * radius)) {
            damage(p, e, splash);
            Vec3 away = e.position().subtract(at);
            e.knockback(0.9, -away.x, -away.z);
            e.hurtMarked = true;
        }
        ServerLevel lvl = level(p);
        Fallback.send(lvl, ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        Fallback.send(lvl, PLASMA, at.x, at.y, at.z, 40, 0.8, 0.8, 0.8, 0.1);
        Fallback.send(lvl, ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 30, 0.5, 0.5, 0.5, 0.2);
        p.level().playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.6f, 0.6f);
    }

    // ------------------------------------------------------------------ Sorts héréditaires

    /** Action différée d'un sort (impact après une chute, rayon qui dure…), avec la puissance du lancer. */
    private record Task(int due, float power, Spell spell, Runnable run) {}
    private static final Map<UUID, java.util.List<Task>> TASKS = new HashMap<>();

    private static void later(ServerPlayer p, Spell s, int delay, Runnable r) {
        TASKS.computeIfAbsent(p.getUUID(), k -> new java.util.ArrayList<>())
                .add(new Task(p.getServer().getTickCount() + delay, power, s, r));
    }

    private static void tickTasks(ServerPlayer p) {
        java.util.List<Task> list = TASKS.get(p.getUUID());
        if (list == null || list.isEmpty()) return;
        int now = p.getServer().getTickCount();
        java.util.List<Task> due = new java.util.ArrayList<>();
        list.removeIf(t -> { if (t.due() <= now) { due.add(t); return true; } return false; });
        if (list.isEmpty()) TASKS.remove(p.getUUID());
        for (Task t : due) {
            if (!p.isAlive()) continue;
            float saved = power;
            power = t.power();
            TOUCHED.clear();
            try {
                t.run().run();
            } finally {
                power = saved;
            }
            SpellLevels.train(p, t.spell(), TOUCHED.size());
            TOUCHED.clear();
        }
    }

    private static Vec3 groundAt(ServerPlayer p, Vec3 at) {
        BlockHitResult down = p.level().clip(new ClipContext(at.add(0, 1, 0), at.add(0, -12, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return down.getType() == HitResult.Type.MISS ? at : down.getLocation();
    }

    private static java.util.List<LivingEntity> near(ServerPlayer p, Vec3 at, double r) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r),
                e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(at) <= r * r);
    }

    private static boolean luneDeSang(ServerPlayer p) {
        Vec3 at = groundAt(p, raycast(p, 24).end());
        ServerLevel lvl = level(p);
        Fallback.send(lvl, BLOOD, at.x, at.y + 9, at.z, 60, 1.2, 1.2, 1.2, 0);
        p.level().playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2f, 0.5f);
        later(p, Spell.LUNE_DE_SANG, 26, () -> {
            float dealt = 0;
            for (LivingEntity e : near(p, at, 7)) {
                float dmg = e.distanceToSqr(at) <= 4 ? 10f : 5f;
                damage(p, e, dmg);
                dealt += dmg * power;
                e.addEffect(eff(MobEffects.WITHER, 80, 0));
            }
            if (dealt > 0) p.heal(Math.min(8f, dealt * 0.25f));
            Fallback.send(lvl, BLOOD, at.x, at.y + 0.5, at.z, 120, 2.5, 0.6, 2.5, 0.1);
            Fallback.send(lvl, ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
            p.level().playSound(null, at.x, at.y, at.z, SoundEvents.WITHER_BREAK_BLOCK, SoundSource.PLAYERS, 1.4f, 0.6f);
        });
        return true;
    }

    private static boolean cometeDeFeu(ServerPlayer p) {
        Vec3 at = groundAt(p, raycast(p, 30).end());
        ServerLevel lvl = level(p);
        Fallback.send(lvl, ParticleTypes.FLAME, at.x, at.y + 0.2, at.z, 40, 2.5, 0.05, 2.5, 0.01);
        p.level().playSound(null, at.x, at.y + 20, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 2f, 0.5f);
        later(p, Spell.COMETE_DE_FEU, 24, () -> {
            for (LivingEntity e : near(p, at, 6)) {
                damage(p, e, e.distanceToSqr(at) <= 4 ? 12f : 6f);
                e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), 120));
                Vec3 away = e.position().subtract(at);
                e.knockback(1.5, -away.x, -away.z);
                e.hurtMarked = true;
            }
            Fallback.send(lvl, ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
            Fallback.send(lvl, ParticleTypes.LAVA, at.x, at.y + 0.5, at.z, 40, 2, 0.5, 2, 0);
            Fallback.send(lvl, ParticleTypes.FLAME, at.x, at.y + 0.5, at.z, 150, 3, 0.5, 3, 0.15);
            p.level().playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 2f, 0.5f);
            p.level().playSound(null, at.x, at.y, at.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 2f, 0.4f);
        });
        return true;
    }

    private static boolean laserDivin(ServerPlayer p) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.6f, 1.8f);
        for (int i = 0; i < 12; i++) {
            later(p, Spell.LASER_DIVIN, 16 + i * 5, () -> {
                Vec3 eye = p.getEyePosition();
                Vec3 end = eye.add(p.getLookAngle().scale(24));
                BlockHitResult b = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                if (b.getType() != HitResult.Type.MISS) end = b.getLocation();
                AABB box = new AABB(eye, end).inflate(0.8);
                Vec3 seg = end.subtract(eye);
                double len2 = seg.lengthSqr();
                for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, box,
                        e -> e != p && e.isAlive() && !e.isSpectator())) {
                    Vec3 c = e.getBoundingBox().getCenter();
                    double t = len2 > 0 ? Math.max(0, Math.min(1, c.subtract(eye).dot(seg) / len2)) : 0;
                    if (c.distanceToSqr(eye.add(seg.scale(t))) > 1.2 * 1.2) continue;
                    damage(p, e, e.isInvertedHealAndHarm() ? 4f : 2f);
                    e.invulnerableTime = 0;
                }
                Vec3 step = seg.normalize().scale(0.5);
                Vec3 pos = eye.add(0, -0.2, 0);
                for (double d = 0; d * d < len2; d += 0.5) {
                    Fallback.send(level(p), ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0);
                    pos = pos.add(step);
                }
                Fallback.send(level(p), ParticleTypes.GLOW, end.x, end.y, end.z, 6, 0.2, 0.2, 0.2, 0.05);
                p.level().playSound(null, end.x, end.y, end.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.6f, 1.6f);
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Outils

    /**
     * Dégâts d'un sort. Sur un joueur, on utilise une source « magie » sans attaquant :
     * le sort blesse donc les joueurs même si le PvP est désactivé sur le serveur.
     */
    private static void damage(ServerPlayer caster, LivingEntity target, float amount) {
        DamageSource src = target instanceof Player
                ? caster.damageSources().magic()
                : caster.damageSources().indirectMagic(caster, caster);
        target.hurt(src, amount * power);
        touch(target);
        if (target instanceof ServerPlayer victim && victim != caster) {
            victim.displayClientMessage(Component.literal("Tu es frappé par la mancie de " + caster.getGameProfile().getName() + " !")
                    .withColor(0xB0141E), true);
        }
    }

    private static void touch(LivingEntity e) {
        if (e != null) TOUCHED.add(e.getUUID());
    }

    /** Effet dont la durée suit la puissance du sort. */
    private static MobEffectInstance eff(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int duration, int amplifier) {
        return new MobEffectInstance(effect, Math.round(duration * power), amplifier);
    }

    private record Hit(Vec3 end, LivingEntity target) {}

    private static Hit raycast(ServerPlayer p, double range) {
        Vec3 start = p.getEyePosition();
        Vec3 end = start.add(p.getLookAngle().scale(range));
        BlockHitResult block = p.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();

        AABB box = p.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0);
        EntityHitResult ent = ProjectileUtil.getEntityHitResult(p, start, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != p,
                start.distanceToSqr(end));
        if (ent != null && ent.getEntity() instanceof LivingEntity le) {
            return new Hit(ent.getLocation(), le);
        }
        return new Hit(end, null);
    }

    private static List<LivingEntity> around(ServerPlayer p, double r) {
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r),
                e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(p) <= r * r);
    }

    private static void line(ServerPlayer p, Vec3 end, ParticleOptions particle) {
        Vec3 start = p.getEyePosition().add(0, -0.2, 0);
        Vec3 dir = end.subtract(start);
        double len = dir.length();
        if (len < 0.01) return;
        Vec3 step = dir.normalize().scale(0.4);
        Vec3 pos = start;
        for (double d = 0; d < len; d += 0.4) {
            Fallback.send(level(p), particle, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0);
            pos = pos.add(step);
        }
    }

    private static void ring(ServerPlayer p, double r, ParticleOptions particle) {
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            Fallback.send(level(p), particle, p.getX() + Math.cos(a) * r, p.getY() + 0.3, p.getZ() + Math.sin(a) * r,
                    1, 0, 0.05, 0, 0);
        }
    }

    private static void sound(ServerPlayer p, SoundEvent ev, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ev, SoundSource.PLAYERS, 1f, pitch);
    }

    private static void bar(ServerPlayer p, Component c) {
        p.displayClientMessage(c, true);
    }

    private static ServerLevel level(ServerPlayer p) {
        return p.serverLevel();
    }
}
