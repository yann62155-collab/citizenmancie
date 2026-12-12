package fr.citizen.competences;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Règles de gain « compilées » (reconstruites à chaque modification depuis le site). */
public final class Rules {
    private Rules() {}

    public record Compiled(Config.Categorie categorie, Config.Regle regle, boolean any, Set<ResourceLocation> ids,
                           List<TagKey<Block>> blockTags, List<TagKey<Item>> itemTags,
                           List<TagKey<EntityType<?>>> entityTags, Config.Mission mission) {

        boolean matchBlock(BlockState state) {
            if (any) return true;
            if (ids.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) return true;
            for (TagKey<Block> t : blockTags) if (state.is(t)) return true;
            return false;
        }

        boolean matchItem(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (any) return true;
            if (ids.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()))) return true;
            for (TagKey<Item> t : itemTags) if (stack.is(t)) return true;
            return false;
        }

        boolean matchEntity(EntityType<?> type) {
            if (any) return true;
            if (ids.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type))) return true;
            for (TagKey<EntityType<?>> t : entityTags) if (type.is(t)) return true;
            return false;
        }
    }

    private static volatile Map<String, List<Compiled>> byType = Map.of();

    public static List<Compiled> of(String type) {
        return byType.getOrDefault(type, List.of());
    }

    /** Pseudo-catégorie utilisée pour les missions automatiques. */
    static final Config.Categorie MISSIONS = missionsCat();

    private static Config.Categorie missionsCat() {
        Config.Categorie c = new Config.Categorie();
        c.id = "missions";
        c.nom = "Missions";
        c.couleur = "#D4AF37";
        return c;
    }

    private static Compiled compile(Config.Categorie c, Config.Regle r, Config.Mission m) {
        boolean any = false;
        Set<ResourceLocation> ids = new HashSet<>();
        List<TagKey<Block>> bt = new ArrayList<>();
        List<TagKey<Item>> it = new ArrayList<>();
        List<TagKey<EntityType<?>>> et = new ArrayList<>();
        for (String cible : r.cibles) {
            if (cible.equals("*")) { any = true; continue; }
            boolean tag = cible.startsWith("#");
            ResourceLocation rl = ResourceLocation.tryParse(tag ? cible.substring(1) : cible);
            if (rl == null) continue;
            if (!tag) { ids.add(rl); continue; }
            bt.add(TagKey.create(Registries.BLOCK, rl));
            it.add(TagKey.create(Registries.ITEM, rl));
            et.add(TagKey.create(Registries.ENTITY_TYPE, rl));
        }
        return new Compiled(c, r, any, Set.copyOf(ids), List.copyOf(bt), List.copyOf(it), List.copyOf(et), m);
    }

    static void rebuild(Config.Data d) {
        Map<String, List<Compiled>> map = new HashMap<>();
        for (Config.Categorie c : d.categories) {
            if (!c.actif) continue;
            for (Config.Regle r : c.regles) {
                if (r.points <= 0 || r.cibles.isEmpty()) continue;
                boolean any = false;
                Set<ResourceLocation> ids = new HashSet<>();
                List<TagKey<Block>> bt = new ArrayList<>();
                List<TagKey<Item>> it = new ArrayList<>();
                List<TagKey<EntityType<?>>> et = new ArrayList<>();
                for (String cible : r.cibles) {
                    if (cible.equals("*")) { any = true; continue; }
                    boolean tag = cible.startsWith("#");
                    ResourceLocation rl = ResourceLocation.tryParse(tag ? cible.substring(1) : cible);
                    if (rl == null) continue;
                    if (!tag) { ids.add(rl); continue; }
                    bt.add(TagKey.create(Registries.BLOCK, rl));
                    it.add(TagKey.create(Registries.ITEM, rl));
                    et.add(TagKey.create(Registries.ENTITY_TYPE, rl));
                }
                map.computeIfAbsent(r.type, k -> new ArrayList<>())
                        .add(new Compiled(c, r, any, Set.copyOf(ids), List.copyOf(bt), List.copyOf(it), List.copyOf(et), null));
            }
        }
        // Missions automatiques : comptées comme des règles, mais validées comme des missions.
        for (Config.Mission m : d.missions) {
            if (!m.automatique()) continue;
            Config.Regle r = new Config.Regle();
            r.id = m.id;
            r.nom = m.nom;
            r.type = m.type;
            r.cibles = m.cibles;
            r.quantite = m.quantite;
            r.points = m.points;
            map.computeIfAbsent(r.type, k -> new ArrayList<>()).add(compile(MISSIONS, r, m));
        }
        byType = map;
    }
}
