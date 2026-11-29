package fr.citizen.competences;

import fr.citizen.competences.network.Net;
import fr.citizen.competences.web.WebPanel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = CitizenCompetences.MODID)
public final class ServerEvents {
    private ServerEvents() {}

    /** Blocs posés par des joueurs (anti-triche : poser puis casser une fleur ne rapporte rien). */
    private static final Map<ResourceKey<Level>, LinkedHashSet<Long>> POSES = new HashMap<>();
    private static final int MAX_POSES = 200_000;
    private static final Map<UUID, Float> FATIGUE = new HashMap<>();
    /** Cultures déjà récompensées à la plantation : replanter au même endroit ne rapporte qu'après une récolte mûre. */
    private static final Map<ResourceKey<Level>, LinkedHashSet<Long>> PLANTEES = new HashMap<>();
    private static int saveTimer = 0;

    // ------------------------------------------------------------------ cycle du serveur

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        Config.load();
        Store.load(event.getServer());
        if (event.getServer().isDedicatedServer() || Config.get().siteEnSolo) WebPanel.start(event.getServer());
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        WebPanel.stop();
        Store.save(true);
        POSES.clear();
        PLANTEES.clear();
        FATIGUE.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++saveTimer >= 600) { // toutes les 30 s si quelque chose a changé
            saveTimer = 0;
            Store.save(false);
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        Commands.register(event.getDispatcher());
    }

    // ------------------------------------------------------------------ joueurs

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Store.Joueur j = Store.get(p);
        j.derniereConnexion = System.currentTimeMillis();
        Store.markDirty();
        Skills.apply(p);
        Net.sync(p);
        if (!j.enAttente.isEmpty()) {
            for (String m : j.enAttente) p.sendSystemMessage(Component.literal(m).withColor(Skills.OR));
            j.enAttente.clear();
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Skills.apply(p);
        p.setHealth(p.getMaxHealth());
        Net.sync(p);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Skills.apply(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Skills.forget(event.getEntity().getUUID());
        FATIGUE.remove(event.getEntity().getUUID());
    }

    /** Endurance : une partie de la fatigue gagnée pendant le tick est annulée (on a faim moins vite). */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        double red = Skills.reductionFaim(p.getUUID());
        if (red <= 0) {
            FATIGUE.remove(p.getUUID());
            return;
        }
        FoodData fd = p.getFoodData();
        float ex = fd.getExhaustionLevel();
        Float last = FATIGUE.get(p.getUUID());
        if (last != null && ex > last) {
            fd.addExhaustion((float) (-(ex - last) * red));
            ex = fd.getExhaustionLevel();
        }
        FATIGUE.put(p.getUUID(), ex);
    }

    // ------------------------------------------------------------------ gains

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer p)) return;
        if (!(event.getLevel() instanceof Level level)) return;
        BlockState placed = event.getPlacedBlock();
        long pos = event.getPos().asLong();
        if (placed.getBlock() instanceof CropBlock) {
            // Une culture plantée n'est pas un « bloc posé » : sa récolte mûre rapporte des points.
            LinkedHashSet<Long> done = PLANTEES.computeIfAbsent(level.dimension(), k -> new LinkedHashSet<>());
            if (!done.add(pos)) return; // déjà récompensée ici (arrachée avant d'être mûre puis replantée)
            trim(done);
            for (Rules.Compiled r : Rules.of("planter")) if (r.matchBlock(placed)) Skills.gagner(p, r, 1);
            return;
        }
        for (Rules.Compiled r : Rules.of("planter")) if (r.matchBlock(placed)) Skills.gagner(p, r, 1);
        LinkedHashSet<Long> set = POSES.computeIfAbsent(level.dimension(), k -> new LinkedHashSet<>());
        set.add(pos);
        trim(set);
    }

    private static void trim(LinkedHashSet<Long> set) {
        if (set.size() <= MAX_POSES) return;
        var it = set.iterator();
        for (int i = 0; i < 1000 && it.hasNext(); i++) { it.next(); it.remove(); }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer p)) return;
        if (!(event.getLevel() instanceof Level level)) return;
        BlockPos pos = event.getPos();
        LinkedHashSet<Long> set = POSES.get(level.dimension());
        boolean pose = set != null && set.remove(pos.asLong());
        Config.Data cfg = Config.get();
        if (pose && cfg.ignorerBlocsPoses) return;
        BlockState state = event.getState();
        if (state.getBlock() instanceof CropBlock crop) {
            if (!crop.isMaxAge(state)) {
                if (cfg.culturesMures) return;
            } else {
                LinkedHashSet<Long> done = PLANTEES.get(level.dimension());
                if (done != null) done.remove(pos.asLong()); // récolte mûre : l'emplacement peut de nouveau rapporter
            }
        }
        for (Rules.Compiled r : Rules.of("casser")) if (r.matchBlock(state)) Skills.gagner(p, r, 1);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof ServerPlayer p) || event.getEntity() == p) return;
        boolean joueur = event.getEntity() instanceof net.minecraft.world.entity.player.Player;
        for (Rules.Compiled r : Rules.of("tuer")) {
            if (joueur && r.any()) continue; // « * » = toutes les créatures, pas les joueurs
            if (r.matchEntity(event.getEntity().getType())) Skills.gagner(p, r, 1);
        }
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ItemStack s = event.getCrafting();
        for (Rules.Compiled r : Rules.of("crafter")) if (r.matchItem(s)) Skills.gagner(p, r, s.getCount());
    }

    @SubscribeEvent
    public static void onSmelt(PlayerEvent.ItemSmeltedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ItemStack s = event.getSmelting();
        for (Rules.Compiled r : Rules.of("fondre")) if (r.matchItem(s)) Skills.gagner(p, r, s.getCount());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFish(ItemFishedEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer p)) return;
        for (ItemStack s : event.getDrops())
            for (Rules.Compiled r : Rules.of("pecher")) if (r.matchItem(s)) Skills.gagner(p, r, 1);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreed(BabyEntitySpawnEvent event) {
        if (event.isCanceled() || !(event.getCausedByPlayer() instanceof ServerPlayer p)) return;
        Entity type = event.getChild() != null ? event.getChild() : event.getParentA();
        if (type == null) return;
        for (Rules.Compiled r : Rules.of("elever")) if (r.matchEntity(type.getType())) Skills.gagner(p, r, 1);
    }
}
