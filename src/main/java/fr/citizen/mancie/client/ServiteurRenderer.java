package fr.citizen.mancie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.citizen.mancie.spell.Mort;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/**
 * Les morts du nécromancien sont dessinés comme des joueurs, avec seulement des skins de Citizen Personnage : le
 * personnage qu'ils imitent, ou des pièces du catalogue. Epic Fight reprend cette peau pour ses animations.
 */
public final class ServiteurRenderer extends HumanoidMobRenderer<Mort, PlayerModel<Mort>> {
   private final PlayerModel<Mort> large;
   private final PlayerModel<Mort> fin;

   public ServiteurRenderer(EntityRendererProvider.Context ctx) {
      super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
      this.large = this.model;
      this.fin = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
      this.addLayer(
         new HumanoidArmorLayer<>(
            this,
            new HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
            new HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
            ctx.getModelManager()
         )
      );
      this.layers.removeIf(l -> l instanceof CustomHeadLayer);
   }

   static PlayerSkin peau(Mort m) {
      Optional<UUID> modele = m.modele();
      String[] a = m.apparence().split(",");
      if (a.length >= 4) {
         try {
            int tete = Integer.parseInt(a[0]);
            int corps = Integer.parseInt(a[1]);
            int jambes = Integer.parseInt(a[2]);
            if (tete >= 0 && corps >= 0 && jambes >= 0) {
               PlayerSkin s = compose(tete, corps, jambes);
               if (s != null) {
                  return s;
               }
            } else if (tete == -2 && a[3].equals("1") && modele.isPresent()) {
               // Skin importé dans Citizen Personnage pour le personnage joué.
               PlayerSkin s = skinPersonnage(modele.get());
               if (s != null) {
                  return s;
               }
            }

            if (a.length == 7) {
               PlayerSkin s = compose(Integer.parseInt(a[4]), Integer.parseInt(a[5]), Integer.parseInt(a[6]));
               if (s != null) {
                  return s;
               }
            }
         } catch (NumberFormatException ignored) {
         }
      }

      return DefaultPlayerSkin.get(modele.orElse(m.getUUID()));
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
      this.model = peau(m).model() == PlayerSkin.Model.SLIM ? this.fin : this.large;
      super.render(m, yaw, pt, pose, buffers, light);
   }

   @Override
   public ResourceLocation getTextureLocation(Mort m) {
      return peau(m).texture();
   }
}
