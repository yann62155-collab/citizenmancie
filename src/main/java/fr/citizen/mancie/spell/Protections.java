package fr.citizen.mancie.spell;

import fr.citizen.mancie.CitizenMancie;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Les serviteurs du nécromancien apparaissent même dans les régions protégées : on passe après WorldGuard (le port
 * NeoForge « WorldGuard (Ported) », ou le plugin sur un serveur hybride) et après tout mod qui annulerait leur arrivée,
 * et on lève le refus quand c'est un de nos morts. Tout passe par réflexion : sans ces mods, rien ne change.
 */
@EventBusSubscriber(modid = "citizenmancie")
public final class Protections {
   private static final String DECISION = "de.kuro.worldguard.api.ProtectionDecisionEvent";
   private static boolean accroche;
   /** Vrai pendant qu'un serviteur entre dans le monde : les refus d'apparition de ce moment le visent. */
   static boolean enInvocation;

   private Protections() {
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent event) {
      if (accroche) {
         return;
      }

      accroche = true;
      worldGuardPorte();
      bukkit();
   }

   private static boolean notreMort(Object o) {
      return o instanceof Entity e && Serviteurs.estServiteur(e);
   }

   // ------------------------------------------------------------ WorldGuard (Ported)

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void worldGuardPorte() {
      Class<?> ev = classe(DECISION, Protections.class.getClassLoader(), Thread.currentThread().getContextClassLoader());
      if (ev == null) {
         return;
      }

      try {
         Consumer handler = (Consumer<Object>)Protections::decision;
         NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, (Class)ev, handler);
         CitizenMancie.LOGGER.info("[Citizen Mancie] Serviteurs : accroché à WorldGuard (Ported).");
      } catch (Throwable t) {
         CitizenMancie.LOGGER.warn("[Citizen Mancie] Serviteurs : WorldGuard (Ported) non accroché : {}", t.toString());
      }
   }

   private static void decision(Object e) {
      try {
         if (Boolean.TRUE.equals(appel(e, "isAllowed"))) {
            return;
         }

         boolean nous = false;
         for (String m : new String[]{"getEntity", "getTarget", "getSubject", "getVictim", "getActor"}) {
            nous |= notreMort(appel(e, m));
         }

         String action = String.valueOf(appel(e, "getAction"));
         if (nous || enInvocation && action.toUpperCase().contains("SPAWN")) {
            e.getClass().getMethod("setAllowed", boolean.class).invoke(e, true);
         }
      } catch (Throwable t) {
         // Version de WorldGuard différente : on laisse sa décision.
      }
   }

   // ------------------------------------------------------------ serveur hybride (plugins Bukkit)

   private static void bukkit() {
      ClassLoader cl = null;
      for (ClassLoader c : new ClassLoader[]{Protections.class.getClassLoader(), Thread.currentThread().getContextClassLoader(), MinecraftServer.class.getClassLoader(), ClassLoader.getSystemClassLoader()}) {
         if (c != null && classe("org.bukkit.Bukkit", c) != null) {
            cl = c;
            break;
         }
      }

      if (cl == null) {
         return;
      }

      try {
         Object pm = Class.forName("org.bukkit.Bukkit", true, cl).getMethod("getPluginManager").invoke(null);
         Object plugin = null;
         Object wg = appel1(pm, "getPlugin", "WorldGuard");
         if (wg != null && Boolean.TRUE.equals(appel(wg, "isEnabled"))) {
            plugin = wg;
         } else if (appel(pm, "getPlugins") instanceof Object[] tous) {
            for (Object p : tous) {
               if (Boolean.TRUE.equals(appel(p, "isEnabled"))) {
                  plugin = p;
                  break;
               }
            }
         }

         if (plugin == null) {
            return;
         }

         Class<?> listenerI = Class.forName("org.bukkit.event.Listener", true, cl);
         Class<?> executorI = Class.forName("org.bukkit.plugin.EventExecutor", true, cl);
         Class<?> prioriteE = Class.forName("org.bukkit.event.EventPriority", true, cl);
         Class<?> pluginI = Class.forName("org.bukkit.plugin.Plugin", true, cl);
         Object haute = prioriteE.getMethod("valueOf", String.class).invoke(null, "HIGHEST");
         Object listener = Proxy.newProxyInstance(cl, new Class<?>[]{listenerI}, (proxy, m, args) -> objet(proxy, m, args));
         Method register = pm.getClass().getMethod("registerEvent", Class.class, listenerI, prioriteE, executorI, pluginI, boolean.class);
         for (String nom : new String[]{"org.bukkit.event.entity.CreatureSpawnEvent", "org.bukkit.event.entity.EntitySpawnEvent"}) {
            Class<?> ev = classe(nom, cl);
            if (ev == null) {
               continue;
            }

            InvocationHandler h = (proxy, m, args) -> {
               if (m.getName().equals("execute") && args != null && args.length == 2 && ev.isInstance(args[1])) {
                  apparition(args[1]);
                  return null;
               }

               return objet(proxy, m, args);
            };
            register.invoke(pm, ev, listener, haute, Proxy.newProxyInstance(cl, new Class<?>[]{executorI}, h), plugin, false);
         }

         CitizenMancie.LOGGER.info("[Citizen Mancie] Serviteurs : accroché aux apparitions Bukkit (après WorldGuard).");
      } catch (Throwable t) {
         CitizenMancie.LOGGER.warn("[Citizen Mancie] Serviteurs : apparitions Bukkit non accrochées : {}", t.toString());
      }
   }

   private static void apparition(Object e) {
      if (!Boolean.TRUE.equals(appel(e, "isCancelled"))) {
         return;
      }

      Object entite = appel(e, "getEntity");
      boolean nous = enInvocation || appel(entite, "getScoreboardTags") instanceof Set<?> tags && tags.contains(Serviteurs.TAG) || notreMort(appel(entite, "getHandle"));
      if (nous) {
         try {
            e.getClass().getMethod("setCancelled", boolean.class).invoke(e, false);
         } catch (Throwable ignored) {
         }
      }
   }

   // ------------------------------------------------------------ outils

   private static Class<?> classe(String nom, ClassLoader... chargeurs) {
      for (ClassLoader cl : chargeurs) {
         if (cl != null) {
            try {
               return Class.forName(nom, false, cl);
            } catch (Throwable ignored) {
            }
         }
      }

      return null;
   }

   private static Object appel(Object o, String m) {
      if (o == null) {
         return null;
      }

      try {
         return o.getClass().getMethod(m).invoke(o);
      } catch (Throwable t) {
         return null;
      }
   }

   private static Object appel1(Object o, String m, String arg) {
      try {
         return o.getClass().getMethod(m, String.class).invoke(o, arg);
      } catch (Throwable t) {
         return null;
      }
   }

   private static Object objet(Object proxy, Method m, Object[] args) {
      return switch (m.getName()) {
         case "equals" -> proxy == args[0];
         case "hashCode" -> System.identityHashCode(proxy);
         case "toString" -> "CitizenMancieServiteurs";
         default -> null;
      };
   }
}
