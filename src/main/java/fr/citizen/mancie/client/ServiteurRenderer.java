package fr.citizen.mancie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Les serviteurs du nécromancien sont des morts qui portent une tête de joueur et un nom : ils sont dessinés en
 * entier avec la peau de cette tête, comme un joueur. Les autres morts gardent leur image habituelle.
 */
public final class ServiteurRenderer extends ZombieRenderer {
   private final Corps large;
   private final Corps fin;

   public ServiteurRenderer(EntityRendererProvider.Context ctx) {
      super(ctx);
      this.large = new Corps(ctx, false);
      this.fin = new Corps(ctx, true);
   }

   static PlayerSkin peau(Zombie z) {
      ItemStack tete = z.getItemBySlot(EquipmentSlot.HEAD);
      if (!tete.is(Items.PLAYER_HEAD) || !z.hasCustomName()) {
         return null;
      }

      ResolvableProfile profil = tete.get(DataComponents.PROFILE);
      if (profil == null) {
         return null;
      }

      // Écho d'un joueur : le skin de son personnage Citizen Personnage, s'il en a un.
      if (profil.id().isPresent()) {
         PlayerSkin perso = skinPersonnage(profil.id().get());
         if (perso != null) {
            return perso;
         }
      }

      return Minecraft.getInstance().getSkinManager().getInsecureSkin(profil.gameProfile());
   }

   private static java.lang.reflect.Method skinPour;
   private static boolean sansPersonnage;

   private static PlayerSkin skinPersonnage(java.util.UUID joueur) {
      if (sansPersonnage) {
         return null;
      }

      try {
         if (skinPour == null) {
            skinPour = Class.forName("fr.citizen.personnage.client.ClientHooks").getMethod("skinPour", java.util.UUID.class);
         }

         return skinPour.invoke(null, joueur) instanceof PlayerSkin s ? s : null;
      } catch (ClassNotFoundException | NoSuchMethodException e) {
         sansPersonnage = true;
         return null;
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         return null;
      }
   }

   @Override
   public void render(Zombie z, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      PlayerSkin peau = peau(z);
      if (peau == null) {
         super.render(z, yaw, pt, pose, buffers, light);
      } else {
         (peau.model() == PlayerSkin.Model.SLIM ? this.fin : this.large).rendre(z, peau, yaw, pt, pose, buffers, light);
      }
   }

   @Override
   public ResourceLocation getTextureLocation(Zombie z) {
      PlayerSkin peau = peau(z);
      return peau != null ? peau.texture() : super.getTextureLocation(z);
   }

   private static final class Corps extends HumanoidMobRenderer<Zombie, PlayerModel<Zombie>> {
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
         // La tête de joueur sert seulement à porter le visage : on ne la dessine pas par-dessus.
         this.layers.removeIf(l -> l instanceof CustomHeadLayer);
      }

      void rendre(Zombie z, PlayerSkin peau, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
         this.peau = peau;
         this.render(z, yaw, pt, pose, buffers, light);
      }

      @Override
      public ResourceLocation getTextureLocation(Zombie z) {
         return this.peau != null ? this.peau.texture() : DefaultPlayerSkin.getDefaultTexture();
      }
   }
}
