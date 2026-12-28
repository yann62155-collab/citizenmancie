package fr.citizen.mancie.client.fx;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * À poser sur une animation, avec les noms auxquels elle répond : l'id du sort pour celle du lancer, « aura_id » pour
 * celle qui dure. La classe étend {@link Fx} et a un constructeur public qui prend un SpellVisualPayload.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Animation {
   String[] value();
}
