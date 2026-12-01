package org.portality.sableresistantborders.utill;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.logging.Level;

public class ItemHelper {
    public static void forceEnchant(ItemStack stack, ServerLevel level, ResourceKey<Enchantment> enchantmentKey, int enchantLevel) {
        Holder<Enchantment> enchantmentHolder = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(enchantmentKey);

        EnchantmentHelper.updateEnchantments(stack, mutable -> {
            mutable.set(enchantmentHolder, enchantLevel);
        });
    }

    public static boolean isChargedRedstone(ItemStack stack, ServerLevel serverLevel){
        Holder<Enchantment> dencityHolder = serverLevel.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.DENSITY);

        return stack.getEnchantmentLevel(dencityHolder) > 0;
    }

    public static boolean isGDMPFuelCell(ItemStack stack, ServerLevel serverLevel){
        Holder<Enchantment> dencityHolder = serverLevel.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.DENSITY);

        return stack.getEnchantmentLevel(dencityHolder) > 0 && stack.is(Items.EXPERIENCE_BOTTLE);
    }
}
