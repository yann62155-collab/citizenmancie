package fr.citizen.mancie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.citizen.mancie.spell.Mort;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Les morts du nécromancien sont dessinés comme des joueurs. Leur peau, dans l'ordre : le personnage Citizen Personnage
 * qu'ils imitent, le skin du joueur (porté par une tête qu'on ne dessine pas, ou celui d'un joueur connecté), sinon un
 * des skins par défaut du jeu.
 */
public final class ServiteurRenderer extends EntityRenderer<Mort> {
   private final Corps large;
   private final Corps fin;

   public ServiteurRenderer(EntityRendererProvider.Context ctx) {
      super(ctx);
      this.large = new Corps(ctx, false);
      this.fin = new Corps(ctx, true);
      this.shadowRadius = 0.5F;
   }

   static PlayerSkin peau(Mort m) {
      Optional<UUID> modele = m.modele();
      String[] a = m.apparence().split(",");
      if (a.length == 4) {
         try {
            int tete = Integer.parseInt(a[0]);
            int corps = Integer.parseInt(a[1]);
            int jambes = Integer.parseInt(a[2]);
            boolean joue = a[3].equals("1");
            if (tete >= 0 && corps >= 0 && jambes >= 0) {
               PlayerSkin s = compose(tete, corps, jambes);
               if (s != null) {
                  return s;
               }
            } else if (tete == -2 && joue && modele.isPresent()) {
               PlayerSkin s = skinPersonnage(modele.get());
               if (s != null) {
                  return s;
               }
            }
         } catch (NumberFormatException ignored) {
         }
      }

      ItemStack tete = m.getItemBySlot(EquipmentSlot.HEAD);
      ResolvableProfile profil = tete.is(Items.PLAYER_HEAD) ? tete.get(DataComponents.PROFILE) : null;
      if (profil != null && !profil.properties().isEmpty()) {
         return Minecraft.getInstance().getSkinManager().getInsecureSkin(profil.gameProfile());
      }

      if (modele.isPresent()) {
         PlayerInfo info = Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getPlayerInfo(modele.get());
         return info != null ? info.getSkin() : DefaultPlayerSkin.get(modele.get());
      }

      return DefaultPlayerSkin.get(m.getUUID());
   }

   // ------------------------------------------------------------ Citizen Personnage (optionnel)

   private static boolean sansPersonnage;
   private static Method skinPour;
   private static Method composer;
   private static Constructor<?> personnage;

   private static boolean charger() {
      if (sansPersonnage) {
         return false;
      }

      try {
         if (composer == null) {
            Class<?> p = Class.forName("fr.citizen.personnage.data.Personnage");
            personnage = p.getConstructor(int.class, int.class, int.class, String.class, String.class);
            composer = Class.forName("fr.citizen.personnage.client.SkinComposer").getMethod("skin", p);
            skinPour = Class.forName("fr.citizen.personnage.client.ClientHooks").getMethod("skinPour", UUID.class);
         }

         return true;
      } catch (ReflectiveOperationException | LinkageError e) {
         sansPersonnage = true;
         return false;
      }
   }

   private static PlayerSkin compose(int tete, int corps, int jambes) {
      if (!charger()) {
         return null;
      }

      try {
         return composer.invoke(null, personnage.newInstance(tete, corps, jambes, "", "")) instanceof PlayerSkin s ? s : null;
      } catch (ReflectiveOperationException | RuntimeException e) {
         return null;
      }
   }

   private static PlayerSkin skinPersonnage(UUID joueur) {
      if (!charger()) {
         return null;
      }

      try {
         return skinPour.invoke(null, joueur) instanceof PlayerSkin s ? s : null;
      } catch (ReflectiveOperationException | RuntimeException e) {
         return null;
      }
   }

   // ------------------------------------------------------------ rendu

   @Override
   public void render(Mort m, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      PlayerSkin peau = peau(m);
      (peau.model() == PlayerSkin.Model.SLIM ? this.fin : this.large).rendre(m, peau, yaw, pt, pose, buffers, light);
   }

   @Override
   public ResourceLocation getTextureLocation(Mort m) {
      return peau(m).texture();
   }

   private static final class Corps extends HumanoidMobRenderer<Mort, PlayerModel<Mort>> {
      private PlayerSkin peau;

      Corps(EntityRendererProvider.Context ctx, boolean fin) {
         super(ctx, new PlayerModel<>(ctx.bakeLayer(fin ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), fin), 0.5F);
         this.addLayer(
            new HumanoidArmorLayer<>(
               this,
               new HumanoidArmorModel<>(ctx.bakeLayer(fin ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR)),
               new HumanoidArmorModel<>(ctx.bakeLayer(fin ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR)),
               ctx.getModelManager()
            )
         );
         // La tête de joueur sert seulement à porter le skin : on ne la dessine pas.
         this.layers.removeIf(l -> l instanceof CustomHeadLayer);
      }

      void rendre(Mort m, PlayerSkin peau, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
         this.peau = peau;
         this.render(m, yaw, pt, pose, buffers, light);
      }

      @Override
      public ResourceLocation getTextureLocation(Mort m) {
         return this.peau != null ? this.peau.texture() : DefaultPlayerSkin.getDefaultTexture();
      }
   }
}
