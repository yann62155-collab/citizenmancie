package fr.citizen.competences;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** Parchemin de l'Académie : remis par les professeurs (/professeur), déposé dans le panneau de compétences. */
public final class ModItems {
    public static final int PAR_POINT = 100;

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CitizenCompetences.MODID);

    public static final DeferredItem<Item> PARCHEMIN = ITEMS.register("parchemin_academie",
            () -> new Parchemin(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));

    private ModItems() {}

    static final class Parchemin extends Item {
        Parchemin(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.literal("Remis par les professeurs de l'Académie.").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal(PAR_POINT + " parchemins = 1 point de compétence.").withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("À déposer dans le panneau des compétences (touche O).").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
