package fr.citizen.mancie.spell;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Fiche d'un sort, à poser sur sa classe. Le mod trouve tout seul les classes qui la portent : il n'y a aucune liste à
 * tenir à jour.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Sort {
   /**
    * Interrupteur. À false, le sort ne se lance plus, disparaît de la roulette et ne peut plus être donné. Les joueurs
    * qui le connaissent le gardent avec son niveau. C'est le serveur qui décide.
    */
   boolean actif() default true;

   /** Nom technique, unique, utilisé par les commandes et la sauvegarde. Ne plus le changer une fois le sort distribué. */
   String id();

   Mancie mancie();

   /** Place du sort dans sa mancie : 1 en premier. */
   int ordre();

   String nom();

   /** {x} grandit avec le niveau du sort, {/x} diminue ; les autres nombres ne bougent pas. */
   String description();

   /** Recharge, en secondes. */
   double recharge();

   int mana();

   /** Vie payée au lancer, en points : 2 points font un cœur. */
   float vie() default 0.0F;

   /** Trop puissant pour être donné avec toute son école : le staff doit le nommer. */
   boolean hereditaire() default false;
}
