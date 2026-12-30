package fr.citizen.mancie.spell;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Serviteurs du nécromancien : des morts au visage humain (une tête de joueur porte leur visage, et le mod les dessine
 * en entier avec ce visage). Ils suivent leur maître et attaquent tout le monde sauf lui, ses autres serviteurs et, tant
 * qu'il n'a pas dit d'attaquer tout le monde, les joueurs de sa faction. Ils tombent en poussière à la fin de leur
 * temps, ou quand leur maître part.
 */
@EventBusSubscriber(modid = "citizenmancie")
public final class Serviteurs {
   public static final String TAG = "citizenmancie_serviteur";
   private static final String CLE = "citizenmancie_serviteur";
   public static final int MAX = 40;
   private static final ResourceLocation FIGE = ResourceLocation.fromNamespaceAndPath("citizenmancie", "serviteur_fige");
   private static final Map<UUID, Ordres> ORDRES = new HashMap<>();
   private static final Map<UUID, Mort> VIVANTS = new LinkedHashMap<>();
   private static final Map<UUID, Faction> FACTIONS = new HashMap<>();
   private static final String[] PRENOMS = {
      "Aldric", "Bertrand", "Cédric", "Dorian", "Edmond", "Fulbert", "Gauvain", "Hugues", "Isambert", "Jehan", "Lancelin", "Mathurin", "Odon", "Perceval",
      "Raoul", "Sigebert", "Thibault", "Ulric", "Valéran", "Wilfrid", "Aénor", "Blanche", "Clémence", "Douce", "Ermengarde", "Frénégonde", "Guenièvre",
      "Héloïse", "Isaure", "Mahaut", "Ombeline", "Pétronille", "Sibylle", "Ysolde"
   };
   private static final String[] SURNOMS = {
      "le Pâle", "le Sans-Tombe", "l'Oublié", "le Maudit", "aux Os Gris", "le Revenu", "la Pâle", "la Sans-Tombe", "l'Oubliée", "des Cendres", "le Muet",
      "du Charnier", "le Froid", "aux Yeux Creux", "de la Brume", "le Déterré", "la Déterrée", "le Silencieux"
   };

   private Serviteurs() {
   }

   private static final class Ordres {
      boolean fige;
      boolean tous;
   }

   private record Faction(String id, long quand) {
   }

   /**
    * Ce qu'un héros garde du personnage qu'il imite : son nom, son apparence (Citizen Personnage), le compte du joueur,
    * ses sorts, et sa force et sa vie quand on les connaît (personnage joué par un joueur connecté).
    */
   public record Heros(String nom, UUID compte, String apparence, GameProfile profil, List<String> sorts, Mancie primordiale, double vie, double force, double armure, double solidite) {
   }

   // ------------------------------------------------------------ invocation

   private static long maintenant(MinecraftServer server) {
      return server.overworld().getGameTime();
   }

   public static Component nomAleatoire(net.minecraft.util.RandomSource r) {
      return Component.literal(PRENOMS[r.nextInt(PRENOMS.length)] + " " + SURNOMS[r.nextInt(SURNOMS.length)]).withColor(0x9CF0A8);
   }

   /** Point où un mort peut se tenir, près de o (ou o lui-même). */
   public static Vec3 place(ServerLevel lvl, Vec3 o) {
      BlockPos b = BlockPos.containing(o);
      for (int dy = 0; dy <= 4; dy++) {
         for (int s : new int[]{1, -1}) {
            BlockPos q = b.above(dy * s);
            if (lvl.getBlockState(q.below()).isSolid() && lvl.getBlockState(q).getCollisionShape(lvl, q).isEmpty() && lvl.getBlockState(q.above()).getCollisionShape(lvl, q.above()).isEmpty()) {
               return new Vec3(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
            }
         }
      }

      return null;
   }

   /** Un mort au visage pris au hasard parmi les skins par défaut du jeu. */
   public static Mort invoquer(ServerPlayer maitre, Vec3 pos, int duree) {
      return invoquer(maitre, pos, duree, false);
   }

   /** fort : mort de la horde, en armure de fer, 1000 points de vie et des coups bien plus lourds. */
   public static Mort invoquer(ServerPlayer maitre, Vec3 pos, int duree, boolean fort) {
      Mort z = creer(maitre, pos, duree, nomAleatoire(maitre.getRandom()), null);
      if (z != null && fort) {
         z.modele(UUID.randomUUID());
         attribut(z, Attributes.MAX_HEALTH, 1000.0);
         z.setHealth(1000.0F);
         attribut(z, Attributes.ATTACK_DAMAGE, 12.0);
         attribut(z, Attributes.ARMOR_TOUGHNESS, 2.0);
         attribut(z, Attributes.KNOCKBACK_RESISTANCE, 0.5);
         ServerLevel lvl = maitre.serverLevel();
         z.setItemSlot(EquipmentSlot.MAINHAND, Runes.arme(enchante(lvl, Items.IRON_SWORD, Enchantments.SHARPNESS, 3, Enchantments.UNBREAKING, 3)));
         z.setItemSlot(EquipmentSlot.CHEST, Runes.armure(new ItemStack(Items.IRON_CHESTPLATE)));
         z.setItemSlot(EquipmentSlot.LEGS, Runes.armure(new ItemStack(Items.IRON_LEGGINGS)));
         z.setItemSlot(EquipmentSlot.FEET, Runes.armure(new ItemStack(Items.IRON_BOOTS)));
         for (EquipmentSlot s : EquipmentSlot.values()) {
            z.setDropChance(s, 0.0F);
         }

         ajouter(maitre, z);
      } else if (z != null) {
         z.modele(UUID.randomUUID());
         Item[] armes = {Items.IRON_SWORD, Items.STONE_SWORD, Items.IRON_AXE, Items.STONE_AXE, Items.AIR};
         Item arme = armes[maitre.getRandom().nextInt(armes.length)];
         if (arme != Items.AIR) {
            z.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(arme));
         }

         if (maitre.getRandom().nextFloat() < 0.4F) {
            z.setItemSlot(EquipmentSlot.CHEST, new ItemStack(maitre.getRandom().nextBoolean() ? Items.CHAINMAIL_CHESTPLATE : Items.LEATHER_CHESTPLATE));
         }

         ajouter(maitre, z);
      }

      return z;
   }

   /** Écho d'un personnage : son apparence, sa force et sa vie, une armure et une lame de légende, et ses sorts. */
   public static Mort invoquerHeros(ServerPlayer maitre, Vec3 pos, int duree, Heros h) {
      boolean prim = h.primordiale() != null;
      Component nom = Component.literal("⚔ " + h.nom() + (prim ? " le Primordial" : "") + " ⚔").withColor(prim ? 0xFFD060 : 0xC8FFD0);
      Mort z = creer(maitre, pos, duree, nom, h);
      if (z == null) {
         return null;
      }

      z.modele(h.compte());
      z.apparence(h.apparence());
      // Le skin Minecraft du joueur, pour les personnages qui le gardent : porté par une tête qu'on ne dessine pas.
      ResolvableProfile profil = h.profil() != null
         ? new ResolvableProfile(h.profil())
         : new ResolvableProfile(Optional.empty(), Optional.ofNullable(h.compte()), new PropertyMap());
      ItemStack tete = new ItemStack(Items.PLAYER_HEAD);
      tete.set(DataComponents.PROFILE, profil);
      z.setItemSlot(EquipmentSlot.HEAD, tete);
      if ((h.profil() == null || h.profil().getProperties().isEmpty()) && h.compte() != null) {
         profil.resolve().thenAccept(complet -> maitre.server.execute(() -> {
            if (z.isAlive()) {
               ItemStack t = new ItemStack(Items.PLAYER_HEAD);
               t.set(DataComponents.PROFILE, complet);
               z.setItemSlot(EquipmentSlot.HEAD, t);
            }
         }));
      }

      ServerLevel lvl = maitre.serverLevel();
      double vie = Math.max(h.vie(), prim ? 100.0 : 60.0);
      attribut(z, Attributes.MAX_HEALTH, vie);
      z.setHealth((float)vie);
      attribut(z, Attributes.ATTACK_DAMAGE, Math.max(h.force(), prim ? 8.0 : 4.0));
      attribut(z, Attributes.ARMOR, h.armure());
      attribut(z, Attributes.ARMOR_TOUGHNESS, Math.max(h.solidite(), 4.0));
      attribut(z, Attributes.MOVEMENT_SPEED, 0.3);
      attribut(z, Attributes.KNOCKBACK_RESISTANCE, 0.8);
      z.setItemSlot(EquipmentSlot.MAINHAND, Runes.arme(enchante(lvl, Items.NETHERITE_SWORD, Enchantments.SHARPNESS, 5, Enchantments.FIRE_ASPECT, 2)));
      z.setItemSlot(EquipmentSlot.CHEST, Runes.armure(enchante(lvl, Items.NETHERITE_CHESTPLATE, Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3)));
      z.setItemSlot(EquipmentSlot.LEGS, Runes.armure(enchante(lvl, Items.NETHERITE_LEGGINGS, Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3)));
      z.setItemSlot(EquipmentSlot.FEET, Runes.armure(enchante(lvl, Items.NETHERITE_BOOTS, Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3)));
      z.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
      for (EquipmentSlot s : EquipmentSlot.values()) {
         z.setDropChance(s, 0.0F);
      }

      z.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duree, prim ? 1 : 0, false, false));
      z.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, duree, 0, false, false));
      ajouter(maitre, z);
      return z;
   }

   private static ItemStack enchante(ServerLevel lvl, Item item, ResourceKey<Enchantment> e1, int n1, ResourceKey<Enchantment> e2, int n2) {
      ItemStack s = new ItemStack(item);
      var reg = lvl.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
      reg.get(e1).ifPresent(h -> s.enchant(h, n1));
      reg.get(e2).ifPresent(h -> s.enchant(h, n2));
      return s;
   }

   private static void attribut(LivingEntity e, Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, double v) {
      AttributeInstance i = e.getAttribute(a);
      if (i != null) {
         i.setBaseValue(v);
      }
   }

   private static Mort creer(ServerPlayer maitre, Vec3 pos, int duree, Component nom, Heros h) {
      ServerLevel lvl = maitre.serverLevel();
      Mort z = ModEntites.MORT.get().create(lvl);
      if (z == null) {
         return null;
      }

      z.moveTo(pos.x, pos.y, pos.z, maitre.getRandom().nextFloat() * 360.0F, 0.0F);
      z.setCanPickUpLoot(false);
      z.setCustomName(nom);
      z.setCustomNameVisible(true);
      for (EquipmentSlot s : EquipmentSlot.values()) {
         z.setDropChance(s, 0.0F);
      }

      z.addTag(TAG);
      CompoundTag d = new CompoundTag();
      d.putUUID("maitre", maitre.getUUID());
      d.putLong("fin", maintenant(maitre.server) + duree);
      if (h != null) {
         d.putBoolean("heros", true);
         d.putBoolean("primordial", h.primordiale() != null);
         ListTag l = new ListTag();
         for (String s : h.sorts()) {
            l.add(StringTag.valueOf(s));
         }

         d.put("sorts", l);
      }

      z.getPersistentData().put(CLE, d);
      return z;
   }

   /** Fait entrer le mort dans le monde ; s'il y en a trop, les plus anciens repartent en poussière. */
   private static void ajouter(ServerPlayer maitre, Mort z) {
      if (!estHeros(z)) {
         List<Mort> siens = new ArrayList<>();
         for (Mort v : VIVANTS.values()) {
            if (maitre.getUUID().equals(maitre(v)) && !estHeros(v)) {
               siens.add(v);
            }
         }

         for (int i = 0; i <= siens.size() - MAX; i++) {
            poussiere(siens.get(i));
         }
      }

      Protections.enInvocation = true;
      try {
         maitre.serverLevel().addFreshEntity(z);
      } finally {
         Protections.enInvocation = false;
      }

      Ordres o = ORDRES.get(maitre.getUUID());
      if (o != null && o.fige) {
         figer(z, true);
      }
   }

   // ------------------------------------------------------------ qui est qui

   private static CompoundTag donnees(Entity e) {
      return e.getPersistentData().getCompound(CLE);
   }

   /** Vrai pour un serviteur dont le maître est là et dont le temps n'est pas fini. */
   static boolean valide(Mort z) {
      MinecraftServer server = z.getServer();
      CompoundTag d = donnees(z);
      return z.getTags().contains(TAG) && server != null && d.hasUUID("maitre") && server.getPlayerList().getPlayer(d.getUUID("maitre")) != null && maintenant(server) <= d.getLong("fin");
   }

   public static boolean estServiteur(Entity e) {
      return e instanceof Mort && e.getTags().contains(TAG);
   }

   public static boolean estHeros(Entity e) {
      return estServiteur(e) && donnees(e).getBoolean("heros");
   }

   public static UUID maitre(Entity e) {
      CompoundTag d = donnees(e);
      return d.hasUUID("maitre") ? d.getUUID("maitre") : null;
   }

   private static String faction(MinecraftServer server, UUID joueur) {
      long t = maintenant(server);
      Faction f = FACTIONS.get(joueur);
      if (f == null || t - f.quand() > 600L) {
         f = new Faction(FactionBridge.factionId(joueur), t);
         FACTIONS.put(joueur, f);
      }

      return f.id();
   }

   /** Vrai si le serviteur z doit attaquer e. */
   static boolean cible(Mort z, LivingEntity e, boolean defense) {
      if (e == null || !e.isAlive() || e == z) {
         return false;
      }

      UUID m = maitre(z);
      if (m == null || e.getUUID().equals(m) || estServiteur(e) && m.equals(maitre(e))) {
         return false;
      }

      if (e instanceof Player pl) {
         if (pl.isCreative() || pl.isSpectator()) {
            return false;
         }

         Ordres o = ORDRES.get(m);
         if (!defense && (o == null || !o.tous) && z.getServer() != null) {
            String f = faction(z.getServer(), m);
            return f == null || !f.equalsIgnoreCase(faction(z.getServer(), pl.getUUID()));
         }

         return true;
      }

      return defense || e instanceof Enemy;
   }

   private static ServerPlayer maitreEnLigne(Mort z) {
      UUID m = maitre(z);
      return m != null && z.getServer() != null ? z.getServer().getPlayerList().getPlayer(m) : null;
   }

   // ------------------------------------------------------------ comportement

   private static void appliquer(Mort z) {
      z.buts().removeAllGoals(g -> true);
      z.cibles().removeAllGoals(g -> true);
      z.buts().addGoal(0, new FloatGoal(z));
      z.buts().addGoal(2, new MeleeAttackGoal(z, 1.15, true));
      z.buts().addGoal(5, new Suivre(z));
      z.buts().addGoal(8, new LookAtPlayerGoal(z, Player.class, 8.0F));
      z.buts().addGoal(8, new RandomLookAroundGoal(z));
      z.cibles().addGoal(1, new Defendre(z));
      z.cibles().addGoal(2, new NearestAttackableTargetGoal<>(z, LivingEntity.class, 5, false, false, e -> cible(z, e, false)));
   }

   /** Revient vers le maître quand il n'y a personne à frapper. */
   private static final class Suivre extends Goal {
      private final Mort z;
      private int attente;

      Suivre(Mort z) {
         this.z = z;
         this.setFlags(EnumSet.of(Goal.Flag.MOVE));
      }

      @Override
      public boolean canUse() {
         ServerPlayer m = maitreEnLigne(this.z);
         Ordres o = m == null ? null : ORDRES.get(m.getUUID());
         return m != null && (o == null || !o.fige) && this.z.getTarget() == null && m.level() == this.z.level() && this.z.distanceToSqr(m) > 36.0;
      }

      @Override
      public boolean canContinueToUse() {
         return this.canUse() && !this.z.getNavigation().isDone();
      }

      @Override
      public void start() {
         this.attente = 0;
      }

      @Override
      public void tick() {
         ServerPlayer m = maitreEnLigne(this.z);
         if (m == null || --this.attente > 0) {
            return;
         }

         this.attente = 10;
         if (this.z.distanceToSqr(m) > 40.0 * 40.0) {
            Vec3 p = place((ServerLevel)this.z.level(), m.position().add(this.z.getRandom().nextGaussian() * 2.0, 0.0, this.z.getRandom().nextGaussian() * 2.0));
            if (p != null) {
               this.z.teleportTo(p.x, p.y, p.z);
            }
         } else {
            this.z.getNavigation().moveTo(m, 1.2);
         }
      }
   }

   /** Frappe ce qui blesse le maître, ou ce que le maître frappe. */
   private static final class Defendre extends TargetGoal {
      private final Mort z;
      private LivingEntity proie;

      Defendre(Mort z) {
         super(z, false);
         this.z = z;
         this.setFlags(EnumSet.of(Goal.Flag.TARGET));
      }

      @Override
      public boolean canUse() {
         ServerPlayer m = maitreEnLigne(this.z);
         if (m == null || m.level() != this.z.level()) {
            return false;
         }

         LivingEntity a = m.getLastHurtByMob();
         if (a == null || m.tickCount - m.getLastHurtByMobTimestamp() > 100) {
            a = m.getLastHurtMob();
            if (a != null && m.tickCount - m.getLastHurtMobTimestamp() > 100) {
               a = null;
            }
         }

         if (a == null || a == this.z.getTarget() || !cible(this.z, a, true)) {
            return false;
         }

         this.proie = a;
         return true;
      }

      @Override
      public void start() {
         this.mob.setTarget(this.proie);
         super.start();
      }
   }

   private static void figer(Mort z, boolean fige) {
      AttributeInstance v = z.getAttribute(Attributes.MOVEMENT_SPEED);
      if (v == null) {
         return;
      }

      v.removeModifier(FIGE);
      if (fige) {
         v.addTransientModifier(new AttributeModifier(FIGE, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
         z.getNavigation().stop();
      }
   }

   /** Le mort retourne à la poussière. */
   public static void poussiere(Mort z) {
      if (z.level() instanceof ServerLevel lvl) {
         lvl.sendParticles(ParticleTypes.SOUL, z.getX(), z.getY() + 1.0, z.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
         lvl.sendParticles(ParticleTypes.LARGE_SMOKE, z.getX(), z.getY() + 0.8, z.getZ(), 8, 0.3, 0.5, 0.3, 0.01);
         lvl.playSound(null, z.getX(), z.getY(), z.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 0.8F, 0.7F);
      }

      VIVANTS.remove(z.getUUID());
      z.discard();
   }

   // ------------------------------------------------------------ ordres

   public static int nombre(UUID maitre) {
      int n = 0;
      for (Mort z : VIVANTS.values()) {
         if (maitre.equals(maitre(z))) {
            n++;
         }
      }

      return n;
   }

   /** 0 : s'arrêter / repartir ; 1 : attaquer tout le monde / épargner la faction ; 2 : renvoyer. */
   public static void ordre(ServerPlayer p, int ordre) {
      UUID m = p.getUUID();
      int n = nombre(m);
      if (n == 0) {
         Magie.bar(p, Component.literal("☠ Tu n'as aucun serviteur.").withColor(0x7CE08A));
         return;
      }

      Ordres o = ORDRES.computeIfAbsent(m, k -> new Ordres());
      String dit;
      if (ordre == 0) {
         o.fige = !o.fige;
         for (Mort z : List.copyOf(VIVANTS.values())) {
            if (m.equals(maitre(z))) {
               figer(z, o.fige);
            }
         }

         dit = o.fige ? "Tes serviteurs ne bougent plus." : "Tes serviteurs repartent.";
      } else if (ordre == 1) {
         o.tous = !o.tous;
         for (Mort z : List.copyOf(VIVANTS.values())) {
            if (m.equals(maitre(z)) && z.getTarget() != null && !cible(z, z.getTarget(), false)) {
               z.setTarget(null);
            }
         }

         dit = o.tous ? "Tes serviteurs attaquent tout le monde, ta faction comprise." : "Tes serviteurs épargnent ta faction.";
      } else {
         for (Mort z : List.copyOf(VIVANTS.values())) {
            if (m.equals(maitre(z))) {
               poussiere(z);
            }
         }

         dit = "Tes serviteurs retournent à la poussière.";
      }

      Magie.bar(p, Component.literal("☠ " + dit + " (" + n + ")").withColor(0x7CE08A));
      p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.0F, ordre == 0 ? 0.6F : 0.9F);
   }

   public static void commande(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         Commands.literal("serviteurs")
            .then(Commands.literal("fige").executes(c -> ordreCommande(c, 0, true)))
            .then(Commands.literal("libere").executes(c -> ordreCommande(c, 0, false)))
            .then(Commands.literal("tous").executes(c -> ordreCommande(c, 1, true)))
            .then(Commands.literal("faction").executes(c -> ordreCommande(c, 1, false)))
            .then(Commands.literal("renvoyer").executes(c -> ordreCommande(c, 2, true)))
      );
   }

   private static int ordreCommande(CommandContext<CommandSourceStack> c, int ordre, boolean voulu) {
      if (!(c.getSource().getEntity() instanceof ServerPlayer p)) {
         return 0;
      }

      Ordres o = ORDRES.computeIfAbsent(p.getUUID(), k -> new Ordres());
      boolean actuel = ordre == 0 ? o.fige : ordre == 1 && o.tous;
      if (ordre == 2 || actuel != voulu) {
         ordre(p, ordre);
      } else {
         Magie.bar(p, Component.literal("☠ C'est déjà fait.").withColor(0x7CE08A));
      }

      return 1;
   }

   // ------------------------------------------------------------ vie des serviteurs

   /** En dernier, même si un mod de protection (WorldGuard…) a refusé l'arrivée : c'est nous qui décidons pour nos morts. */
   @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST, receiveCanceled = true)
   public static void onJoin(EntityJoinLevelEvent event) {
      if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mort z) || !z.getTags().contains(TAG)) {
         return;
      }

      if (!valide(z)) {
         // Chargé après la fin de son temps, ou sans son maître : il ne revient pas.
         event.setCanceled(true);
         return;
      }

      event.setCanceled(false);
      appliquer(z);
      VIVANTS.put(z.getUUID(), z);
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent event) {
      if (!event.getLevel().isClientSide() && event.getEntity() instanceof Mort z && z.getTags().contains(TAG)) {
         VIVANTS.remove(z.getUUID());
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
      UUID m = event.getEntity().getUUID();
      for (Mort z : List.copyOf(VIVANTS.values())) {
         if (m.equals(maitre(z))) {
            poussiere(z);
         }
      }

      ORDRES.remove(m);
   }

   @SubscribeEvent
   public static void onDrops(LivingDropsEvent event) {
      if (estServiteur(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onXp(LivingExperienceDropEvent event) {
      if (estServiteur(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent.Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % 5 != 0 || VIVANTS.isEmpty()) {
         return;
      }

      long t = maintenant(server);
      Iterator<Mort> it = List.copyOf(VIVANTS.values()).iterator();
      while (it.hasNext()) {
         Mort z = it.next();
         if (z.isRemoved()) {
            VIVANTS.remove(z.getUUID());
            continue;
         }

         CompoundTag d = donnees(z);
         if (!d.getBoolean("plein") && z.tickCount > 2) {
            // La rune de Vie des armures ajoute des points de vie une fois l'armure portée : on remplit la barre.
            z.setHealth(z.getMaxHealth());
            d.putBoolean("plein", true);
         }

         ServerPlayer m = maitreEnLigne(z);
         if (m == null || t > d.getLong("fin")) {
            poussiere(z);
            continue;
         }

         if (d.getBoolean("heros") && t >= d.getLong("prochain")) {
            if (sortDuHeros(z, d)) {
               d.putLong("prochain", t + (d.getBoolean("primordial") ? 50L : 80L));
            }
         }
      }
   }

   /** Le héros lance un des sorts de celui qu'il imite, s'il a quelqu'un à portée. */
   private static boolean sortDuHeros(Mort z, CompoundTag d) {
      LivingEntity cible = z.getTarget();
      if (cible == null || !cible.isAlive() || z.distanceToSqr(cible) > 22.0 * 22.0 || !z.hasLineOfSight(cible)) {
         return false;
      }

      List<Spell> sorts = new ArrayList<>();
      for (Tag t : d.getList("sorts", Tag.TAG_STRING)) {
         Spell s = Spell.byId(t.getAsString());
         if (s != null && s.actif() && !s.interdit() && s.portee() > 0.0) {
            sorts.add(s);
         }
      }

      if (sorts.isEmpty()) {
         return false;
      }

      Spell s = sorts.get(z.getRandom().nextInt(sorts.size()));
      Vec3 oeil = z.getEyePosition();
      Vec3 but = cible.getEyePosition().subtract(0.0, 0.4, 0.0);
      Vec3 dir = but.subtract(oeil).normalize();
      Vec3 de = oeil.add(dir.scale(0.6)).add(0.0, -0.3, 0.0);
      SpellVisualPayload v = new SpellVisualPayload(de.x, de.y, de.z, dir.x, dir.y, dir.z, but.x, but.y, but.z, z.getId(), d.getBoolean("primordial") ? 10 : 5, s.visuel());
      ServerLevel lvl = (ServerLevel)z.level();
      for (ServerPlayer q : lvl.players()) {
         if (q.distanceToSqr(de) <= 4096.0 && q.connection.hasChannel(SpellVisualPayload.TYPE)) {
            PacketDistributor.sendToPlayer(q, v, new CustomPacketPayload[0]);
         }
      }

      lvl.playSound(null, z.getX(), z.getY(), z.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.2F, 0.8F);
      float degats = d.getBoolean("primordial") ? 11.0F : 7.0F;
      cible.hurt(z.damageSources().indirectMagic(z, z), degats);
      lvl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, but.x, but.y, but.z, 10, 0.3, 0.3, 0.3, 0.03);
      CitizenMancie.LOGGER.debug("[Citizen Mancie] Héros {} lance {}", z.getName().getString(), s.id());
      return true;
   }
}
