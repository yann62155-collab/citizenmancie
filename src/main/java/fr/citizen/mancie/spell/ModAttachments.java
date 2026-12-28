package fr.citizen.mancie.spell;

import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries.Keys;

public final class ModAttachments {
   public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(Keys.ATTACHMENT_TYPES, "citizenmancie");
   public static final Supplier<AttachmentType<MancieData>> DATA = ATTACHMENTS.register(
      "data", () -> AttachmentType.builder(() -> MancieData.EMPTY).serialize(MancieData.CODEC).copyOnDeath().build()
   );

   private ModAttachments() {
   }
}
