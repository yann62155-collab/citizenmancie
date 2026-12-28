package fr.citizen.mancie.spell;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.network.MondesPayload;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Portes ouvertes par la Porte des six mancies : une par lanceur, gardées dans la sauvegarde du monde. Elles mènent
 * au spawn d'un monde choisi au lancer (les mondes de Citizen Mondes compris). Relancer le sort referme la sienne.
 */
@EventBusSubscriber(modid = "citizenmancie")
public final class Portes {
   public static final String SORT = "porte_des_mancies";
   /** Phases du visuel, après celles du rituel (0 rite, 1 ouverture, 2 rituel brisé). */
   public static final int PORTE = 3;
   public static final int DISSIPE = 4;
   /** Place à garder libre : demi-largeur et hauteur, en blocs. */
   public static final int DEMI = 2;
   public static final int HAUTEUR = 7;
   /** Zone de passage, autour du centre de l'ouverture. */
   private static final double PASSAGE_LARGE = 1.9;
   private static final double PASSAGE_BAS = 0.6;
   private static final double PASSAGE_HAUT = 5.0;
   private static final double PASSAGE_EPAIS = 0.45;
   private static final int RAPPEL = 40;
   private static final double VUE = 128.0;
   private static final long DELAI = 60L;
   private static final long CHOIX_VALIDE = 1200L;
   private static final Map<UUID, Long> DERNIER_PASSAGE = new HashMap<>();
   private static final Map<UUID, Long> PROPOSE = new HashMap<>();
   private static final Map<UUID, String> CHOISI = new HashMap<>();
   private static boolean prevenu = false;

   private Portes() {
   }

   public record Porte(UUID maitre, String nomMaitre, ResourceKey<Level> monde, Vec3 o, boolean enZ, String destination) {
      CompoundTag ecrire() {
         CompoundTag t = new CompoundTag();
         t.putUUID("maitre", this.maitre);
         t.putString("nom", this.nomMaitre);
         t.putString("monde", this.monde.location().toString());
         t.putDouble("x", this.o.x);
         t.putDouble("y", this.o.y);
         t.putDouble("z", this.o.z);
         t.putBoolean("enZ", this.enZ);
         t.putString("destination", this.destination);
         return t;
      }

      static Porte lire(CompoundTag t) {
         ResourceKey<Level> monde = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("monde")));
         return new Porte(t.getUUID("maitre"), t.getString("nom"), monde, new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), t.getBoolean("enZ"), t.getString("destination"));
      }

      /** Zone de passage : l'ouverture, dans le plan de la porte. */
      AABB passage() {
         double cx = this.o.x;
         double cz = this.o.z;
         double lx = this.enZ ? PASSAGE_EPAIS : PASSAGE_LARGE;
         double lz = this.enZ ? PASSAGE_LARGE : PASSAGE_EPAIS;
         return new AABB(cx - lx, this.o.y + PASSAGE_BAS, cz - lz, cx + lx, this.o.y + PASSAGE_HAUT, cz + lz);
      }
   }

   static final class Donnees extends SavedData {
      final List<Porte> portes = new ArrayList<>();

      static Donnees charger(CompoundTag tag, HolderLookup.Provider lookup) {
         Donnees d = new Donnees();
         for (Tag t : tag.getList("portes", Tag.TAG_COMPOUND)) {
            try {
               d.portes.add(Porte.lire((CompoundTag)t));
            } catch (RuntimeException e) {
               CitizenMancie.LOGGER.warn("[Citizen Mancie] Porte illisible ignorée : {}", e.toString());
            }
         }

         return d;
      }

      @Override
      public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
         ListTag l = new ListTag();
         for (Porte p : this.portes) {
            l.add(p.ecrire());
         }

         tag.put("portes", l);
         return tag;
      }
   }

   private static Donnees donnees(MinecraftServer server) {
      return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Donnees::new, Donnees::charger, null), "citizenmancie_portes");
   }

   public static Porte de(MinecraftServer server, UUID maitre) {
      for (Porte p : donnees(server).portes) {
         if (p.maitre().equals(maitre)) {
            return p;
         }
      }

      return null;
   }

   /** Vrai si une porte de ce monde est à moins de r blocs. */
   public static boolean proche(ServerLevel lvl, Vec3 o, double r) {
      for (Porte p : donnees(lvl.getServer()).portes) {
         if (p.monde() == lvl.dimension() && p.o().distanceTo(o) < r) {
            return true;
         }
      }

      return false;
   }

   /** Vrai si l'arche tient à cet endroit : rien de solide dans sa largeur et sa hauteur. */
   public static boolean libre(ServerLevel lvl, Vec3 o, boolean enZ) {
      BlockPos base = BlockPos.containing(o.x, o.y + 0.01, o.z);
      for (int l = -DEMI; l <= DEMI; l++) {
         for (int h = 0; h < HAUTEUR; h++) {
            BlockPos q = enZ ? base.offset(0, h, l) : base.offset(l, h, 0);
            BlockState s = lvl.getBlockState(q);
            if (!s.canBeReplaced() && !s.getCollisionShape(lvl, q).isEmpty()) {
               return false;
            }
         }
      }

      return true;
   }

   public static Porte ouvrir(ServerPlayer maitre, Vec3 o, boolean enZ, String destination) {
      Donnees d = donnees(maitre.server);
      d.portes.removeIf(p -> p.maitre().equals(maitre.getUUID()));
      Porte p = new Porte(maitre.getUUID(), maitre.getGameProfile().getName(), maitre.serverLevel().dimension(), o, enZ, destination);
      d.portes.add(p);
      d.setDirty();
      return p;
   }

   /** Referme la porte de ce lanceur ; faux s'il n'en avait pas. */
   public static boolean fermer(MinecraftServer server, UUID maitre) {
      Porte p = de(server, maitre);
      if (p == null) {
         return false;
      }

      Donnees d = donnees(server);
      d.portes.remove(p);
      d.setDirty();
      ServerLevel lvl = server.getLevel(p.monde());
      if (lvl != null) {
         montrer(lvl, visuel(p, DISSIPE));
         lvl.playSound(null, p.o().x, p.o().y + 3.0, p.o().z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 3.0F, 0.6F);
         lvl.playSound(null, p.o().x, p.o().y + 3.0, p.o().z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 3.0F, 0.5F);
      }

      CitizenMancie.LOGGER.info("[Citizen Mancie] Porte de {} refermée ({})", p.nomMaitre(), p.monde().location());
      return true;
   }

   // ------------------------------------------------------------ choix du monde

   /** Montre au lanceur la liste des mondes ; le rituel commence quand il en a choisi un. */
   public static void proposer(ServerPlayer p) {
      if (!p.connection.hasChannel(MondesPayload.TYPE)) {
         Magie.bar(p, Component.literal("Il faut le mod Citizen Mancie pour choisir le monde de la porte.").withColor(11154227));
         return;
      }

      PROPOSE.put(p.getUUID(), p.serverLevel().getGameTime());
      PacketDistributor.sendToPlayer(p, new MondesPayload(mondes(p.server)), new CustomPacketPayload[0]);
   }

   /** Le lanceur a choisi : le sort est relancé avec ce monde, en repassant par toutes les vérifications. */
   public static void choix(ServerPlayer p, String monde) {
      Long quand = PROPOSE.remove(p.getUUID());
      if (quand == null || p.serverLevel().getGameTime() - quand > CHOIX_VALIDE) {
         return;
      }

      if (resoudre(p.server, monde) == null) {
         Magie.bar(p, Component.literal("Le monde « " + monde + " » n'existe pas ou n'est pas chargé.").withColor(11154227));
         return;
      }

      CHOISI.put(p.getUUID(), monde);
      SpellCaster.cast(p, SORT);
      CHOISI.remove(p.getUUID());
   }

   /** Monde choisi juste avant ce lancer, ou null. */
   public static String choisi(ServerPlayer p) {
      return CHOISI.get(p.getUUID());
   }

   public static List<String> mondes(MinecraftServer server) {
      List<String> l = new ArrayList<>();
      for (ServerLevel lvl : server.getAllLevels()) {
         String n = nom(lvl);
         if (!l.contains(n)) {
            l.add(n);
         }
      }

      l.sort((a, b) -> rang(a) != rang(b) ? Integer.compare(rang(a), rang(b)) : a.compareTo(b));
      return l;
   }

   private static int rang(String n) {
      return switch (n) {
         case "overworld" -> 0;
         case "nether" -> 1;
         case "end" -> 2;
         default -> 3;
      };
   }

   // ------------------------------------------------------------ Citizen Mondes

   private static Method methode(String classe, String nom, Class<?>... types) {
      try {
         return Class.forName(classe).getMethod(nom, types);
      } catch (ClassNotFoundException e) {
         return null;
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         if (!prevenu) {
            prevenu = true;
            CitizenMancie.LOGGER.warn("[Citizen Mancie] Lecture de Citizen Mondes impossible : {}", e.toString());
         }

         return null;
      }
   }

   private static Object appeler(Method m, Object... args) {
      if (m == null) {
         return null;
      }

      try {
         return m.invoke(null, args);
      } catch (ReflectiveOperationException | RuntimeException e) {
         if (!prevenu) {
            prevenu = true;
            CitizenMancie.LOGGER.warn("[Citizen Mancie] Appel à Citizen Mondes impossible : {}", e.toString());
         }

         return null;
      }
   }

   public static String nom(ServerLevel lvl) {
      Object n = appeler(methode("fr.citizen.mondes.MondeManager", "nomDe", ServerLevel.class), lvl);
      if (n instanceof String s) {
         return s;
      }

      ResourceKey<Level> k = lvl.dimension();
      if (k == Level.OVERWORLD) {
         return "overworld";
      } else if (k == Level.NETHER) {
         return "nether";
      } else {
         return k == Level.END ? "end" : k.location().toString();
      }
   }

   public static ServerLevel resoudre(MinecraftServer server, String nom) {
      Object l = appeler(methode("fr.citizen.mondes.MondeManager", "resolve", MinecraftServer.class, String.class), server, nom);
      if (l instanceof ServerLevel lvl) {
         return lvl;
      }

      for (ServerLevel lvl : server.getAllLevels()) {
         if (nom(lvl).equals(nom) || lvl.dimension().location().toString().equals(nom)) {
            return lvl;
         }
      }

      return null;
   }

   /** Envoie au spawn du monde : celui réglé dans Citizen Mondes, sinon un endroit sûr. */
   private static void envoyer(ServerPlayer p, ServerLevel lvl) {
      Method m = methode("fr.citizen.mondes.Teleports", "toSpawn", ServerPlayer.class, ServerLevel.class);
      if (m != null) {
         try {
            m.invoke(null, p, lvl);
            return;
         } catch (ReflectiveOperationException | RuntimeException e) {
            CitizenMancie.LOGGER.warn("[Citizen Mancie] Téléportation par Citizen Mondes impossible : {}", e.toString());
         }
      }

      BlockPos base = lvl.dimension() == Level.OVERWORLD ? lvl.getSharedSpawnPos() : lvl.dimension() == Level.END ? ServerLevel.END_SPAWN_POINT : BlockPos.ZERO;
      BlockPos sur = sur(lvl, base.getX(), base.getZ());
      p.teleportTo(lvl, sur.getX() + 0.5, sur.getY(), sur.getZ() + 0.5, p.getYRot(), 0.0F);
   }

   private static BlockPos sur(ServerLevel lvl, int x, int z) {
      lvl.getChunk(x >> 4, z >> 4);
      if (!lvl.dimensionType().hasCeiling()) {
         int y = lvl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
         if (y > lvl.getMinBuildHeight() + 1) {
            return new BlockPos(x, y, z);
         }
      } else {
         for (int y = 32; y < lvl.dimensionType().logicalHeight() - 2; y++) {
            BlockPos q = new BlockPos(x, y, z);
            if (lvl.getBlockState(q.below()).isSolid() && lvl.getBlockState(q).isAir() && lvl.getBlockState(q.above()).isAir()) {
               return q;
            }
         }
      }

      BlockPos q = new BlockPos(x, Math.max(lvl.getMinBuildHeight() + 2, 64), z);
      lvl.setBlockAndUpdate(q.below(), net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState());
      lvl.setBlockAndUpdate(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
      lvl.setBlockAndUpdate(q.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
      return q;
   }

   // ------------------------------------------------------------ vie des portes

   public static SpellVisualPayload visuel(Porte p, int phase) {
      return new SpellVisualPayload(p.o().x, p.o().y, p.o().z, phase, p.enZ() ? 1.0 : 0.0, 0.0, 0.0, 1.0, 0.0, -1, 1, SORT);
   }

   /** Envoie un visuel aux joueurs qui ont le mod et sont assez près. */
   public static void montrer(ServerLevel lvl, SpellVisualPayload v) {
      Vec3 o = new Vec3(v.x(), v.y(), v.z());
      for (ServerPlayer q : lvl.players()) {
         if (q.position().distanceToSqr(o) <= VUE * VUE && q.connection.hasChannel(SpellVisualPayload.TYPE)) {
            PacketDistributor.sendToPlayer(q, v, new CustomPacketPayload[0]);
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent.Post event) {
      MinecraftServer server = event.getServer();
      long t = server.getTickCount();
      Donnees d = donnees(server);
      for (Porte p : List.copyOf(d.portes)) {
         ServerLevel lvl = server.getLevel(p.monde());
         if (lvl == null || !lvl.isLoaded(BlockPos.containing(p.o()))) {
            continue;
         }

         if ((t + Math.abs(p.maitre().hashCode())) % RAPPEL == 0) {
            montrer(lvl, visuel(p, PORTE));
            lvl.playSound(null, p.o().x, p.o().y + 2.8, p.o().z, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.4F, 0.8F);
         }

         if (t % 4 == 0) {
            sansMod(lvl, p, t);
         }

         for (ServerPlayer q : lvl.getEntitiesOfClass(ServerPlayer.class, p.passage())) {
            if (!q.isSpectator() && q.isAlive() && !q.isPassenger()) {
               passer(q, p);
            }
         }
      }
   }

   /** Les joueurs sans le mod (consoles) voient l'ouverture en particules. */
   private static void sansMod(ServerLevel lvl, Porte p, long t) {
      double c = p.o().y + 2.85;
      for (ServerPlayer q : lvl.players()) {
         if (q.connection.hasChannel(SpellVisualPayload.TYPE) || q.position().distanceToSqr(p.o()) > 64.0 * 64.0) {
            continue;
         }

         for (int i = 0; i < 10; i++) {
            double a = t * 0.15 + i * Math.PI / 5.0;
            double l = Math.cos(a) * 1.9;
            double x = p.o().x + (p.enZ() ? 0.0 : l);
            double z = p.o().z + (p.enZ() ? l : 0.0);
            lvl.sendParticles(q, ParticleTypes.PORTAL, true, x, c + Math.sin(a) * 1.9, z, 1, 0.0, 0.0, 0.0, 0.0);
         }

         lvl.sendParticles(q, ParticleTypes.REVERSE_PORTAL, true, p.o().x, c, p.o().z, 6, p.enZ() ? 0.05 : 0.8, 0.8, p.enZ() ? 0.8 : 0.05, 0.02);
      }
   }

   private static void passer(ServerPlayer q, Porte p) {
      long t = q.server.getTickCount();
      Long avant = DERNIER_PASSAGE.get(q.getUUID());
      if (avant != null && t - avant < DELAI) {
         return;
      }

      DERNIER_PASSAGE.put(q.getUUID(), t);
      ServerLevel dest = resoudre(q.server, p.destination());
      if (dest == null) {
         Magie.bar(q, Component.literal("La porte ne mène plus nulle part : le monde « " + p.destination() + " » n'existe plus.").withColor(11154227));
         return;
      }

      q.serverLevel().playSound(null, q.getX(), q.getY(), q.getZ(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.5F, 1.2F);
      envoyer(q, dest);
      DERNIER_PASSAGE.put(q.getUUID(), (long)q.server.getTickCount());
      dest.playSound(null, q.getX(), q.getY(), q.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5F, 0.6F);
   }

   // ------------------------------------------------------------ staff

   public static void commande(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         Commands.literal("mancie")
            .requires(s -> s.hasPermission(2))
            .then(
               Commands.literal("portes")
                  .executes(Portes::liste)
                  .then(Commands.literal("fermer").then(Commands.argument("lanceur", StringArgumentType.word()).executes(Portes::fermerStaff)))
            )
      );
   }

   private static int liste(CommandContext<CommandSourceStack> c) {
      CommandSourceStack src = c.getSource();
      List<Porte> l = donnees(src.getServer()).portes;
      src.sendSystemMessage(Component.literal("── Portes des six mancies ──").withColor(0xD8B0FF));
      if (l.isEmpty()) {
         src.sendSystemMessage(Component.literal("Aucune porte ouverte.").withStyle(ChatFormatting.GRAY));
      }

      for (Porte p : l) {
         src.sendSystemMessage(
            Component.literal(" ✦ " + p.nomMaitre())
               .withColor(0xD8B0FF)
               .append(Component.literal("  " + p.monde().location() + " " + (int)p.o().x + " " + (int)p.o().y + " " + (int)p.o().z + "  →  " + p.destination()).withStyle(ChatFormatting.GRAY))
         );
      }

      return l.size();
   }

   private static int fermerStaff(CommandContext<CommandSourceStack> c) {
      String nom = StringArgumentType.getString(c, "lanceur");
      for (Porte p : List.copyOf(donnees(c.getSource().getServer()).portes)) {
         if (p.nomMaitre().equalsIgnoreCase(nom)) {
            fermer(c.getSource().getServer(), p.maitre());
            c.getSource().sendSuccess(() -> Component.literal("Porte de " + p.nomMaitre() + " refermée."), true);
            return 1;
         }
      }

      c.getSource().sendFailure(Component.literal("Aucune porte ouverte par " + nom + "."));
      return 0;
   }
}
