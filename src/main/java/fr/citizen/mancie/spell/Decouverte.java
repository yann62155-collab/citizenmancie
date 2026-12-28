package fr.citizen.mancie.spell;

import fr.citizen.mancie.CitizenMancie;
import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.util.List;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.Type;

/** Trouve dans le jar du mod les classes qui portent une annotation, sans les charger. */
public final class Decouverte {
   private Decouverte() {
   }

   /** Noms des classes, dans l'ordre alphabétique pour que le résultat soit toujours le même. */
   public static List<String> classes(Class<? extends Annotation> annotation) {
      Type cherche = Type.getType(annotation);
      return LoadingModList.get().getModFileById(CitizenMancie.MODID).getFile().getScanResult().getAnnotations().stream()
         .filter(a -> a.targetType() == ElementType.TYPE && a.annotationType().equals(cherche))
         .map(a -> a.memberName())
         .sorted()
         .toList();
   }
}
