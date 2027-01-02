package fr.citizen.mancie.spell;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Auras des mains : un objet par mancie, tenu dans la deuxième main. Tant qu'un mancien de cette mancie le tient,
 * ses deux mains sont entourées de l'aura, et les joueurs autour la voient (animation « mains_id »).
 */
public final class AuraMains {
   public static final DeferredRegister<Item> OBJETS = DeferredRegister.create(Registries.ITEM, "citizenmancie");
   public static final Map<Mancie, DeferredHolder<Item, Item>> AURAS = new EnumMap<>(Mancie.class);
   private static final int RAPPEL = 10;

   static {
      for (Mancie m : Mancie.values()) {
         AURAS.put(m, OBJETS.register("aura_" + m.id(), () -> new Objet(m)));
      }
   }

   private AuraMains() {
   }

   public static void register(IEventBus modBus) {
      OBJETS.register(modBus);
   }

   /** L'objet d'aura : ne se pose pas, ne s'use pas, brille. */
   public static final class Objet extends Item {
      private final Mancie mancie;

      Objet(Mancie m) {
         super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
         this.mancie = m;
      }

      public Mancie mancie() {
         return this.mancie;
      }

      @Override
      public boolean isFoil(ItemStack stack) {
         return true;
      }
   }

   private static boolean mancien(ServerPlayer p, Mancie m) {
      for (String id : p.getData(ModAttachments.DATA).spells()) {
         Spell s = Spell.byId(id);
         if (s != null && s.mancie() == m) {
            return true;
         }
      }

      return false;
   }

   /** Appelé à chaque tick du joueur : rappel régulier de l'animation aux joueurs proches. */
   static void tick(ServerPlayer p) {
      if (p.tickCount % RAPPEL != 0 || !(p.getOffhandItem().getItem() instanceof Objet o) || !p.isAlive() || p.isSpectator() || p.isInvisible()) {
         return;
      }

      if (!mancien(p, o.mancie())) {
         return;
      }

      Vec3 pos = p.position();
      Vec3 look = p.getLookAngle();
      SpellVisualPayload v = new SpellVisualPayload(pos.x, pos.y, pos.z, look.x, look.y, look.z, pos.x, pos.y, pos.z, p.getId(), 1, "mains_" + o.mancie().id());
      for (ServerPlayer q : p.serverLevel().players()) {
         if (q.distanceToSqr(p) <= 4096.0 && q.connection.hasChannel(SpellVisualPayload.TYPE)) {
            PacketDistributor.sendToPlayer(q, v, new CustomPacketPayload[0]);
         }
      }
   }

   /** /mancie aura <joueur> <mancie> : donne l'aura des mains de cette mancie. */
   public static void commande(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         Commands.literal("mancie")
            .requires(s -> s.hasPermission(2))
            .then(
               Commands.literal("aura")
                  .then(
                     Commands.argument("joueur", EntityArgument.player())
                        .then(Commands.argument("mancie", StringArgumentType.word()).suggests((c, b) -> {
                           for (Mancie m : Mancie.values()) {
                              b.suggest(m.id());
                           }

                           return b.buildFuture();
                        }).executes(c -> {
                           ServerPlayer cible = EntityArgument.getPlayer(c, "joueur");
                           Mancie m = Mancie.byId(StringArgumentType.getString(c, "mancie"));
                           if (m == null) {
                              c.getSource().sendFailure(Component.literal("Mancie inconnue."));
                              return 0;
                           }

                           ItemStack s = new ItemStack(AURAS.get(m).get());
                           if (!cible.getInventory().add(s)) {
                              cible.drop(s, false);
                           }

                           c.getSource().sendSuccess(() -> Component.literal("Aura des mains (" + m.displayName() + ") donnée à " + cible.getGameProfile().getName() + "."), true);
                           return 1;
                        }))
                  )
            )
      );
   }
}
