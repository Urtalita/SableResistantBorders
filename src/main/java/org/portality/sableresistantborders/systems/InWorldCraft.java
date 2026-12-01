package org.portality.sableresistantborders.systems;

import com.simibubi.create.AllEnchantments;
import com.simibubi.create.AllItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import org.portality.sableresistantborders.utill.ItemHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

public enum InWorldCraft {
    UPGRADED_BACKTANK(
            List.of(AllItems.COPPER_BACKTANK.get(), AllItems.PRECISION_MECHANISM.get()),
            AllItems.COPPER_BACKTANK.get(),
            InWorldCraft::canUpgradeBacktank,
            InWorldCraft::upgradeBacktank,
            false, true
    ),

    ENERGISED_REDSTONE(
            List.of(Items.REDSTONE, Items.LAPIS_LAZULI, Items.ENDER_PEARL),
            Items.REDSTONE,
            InWorldCraft::canEnergiseRedstone,
            InWorldCraft::energiseRedstone,
            false, true
    ),


    GDMP_FUEL_CELL(
            List.of(Items.REDSTONE, Items.GLASS_BOTTLE, AllItems.ZINC_NUGGET.get(), Items.GOLD_NUGGET),
            Items.EXPERIENCE_BOTTLE,
            InWorldCraft::canMakeFuelCell,
            InWorldCraft::makeFuelCell,
            false, true
    ),

    MODERNISED_BACKTANK(
            List.of(AllItems.COPPER_BACKTANK.get(), Items.COPPER_BLOCK, Items.REDSTONE, AllItems.BRASS_SHEET.value()),
            AllItems.COPPER_BACKTANK.get(),
            InWorldCraft::canModerniseBacktank,
            InWorldCraft::moderniseBacktank,
            false, true
    )
    ;

    private final List<Item> ingredients;
    private final Item result;
    private final BiPredicate<ItemEntity, ServerLevel> extraCondition;
    private final BiConsumer<ItemEntity, ServerLevel> customAction;
    private final boolean secret;
    private boolean opened;

    InWorldCraft(List<Item> ingredients, Item result, boolean secret, boolean oppened) {
        this(ingredients, result, (entity, level) -> true, null, secret, oppened);
    }

    InWorldCraft(
            List<Item> ingredients,
            Item result,
            BiPredicate<ItemEntity, ServerLevel> extraCondition,
            BiConsumer<ItemEntity, ServerLevel> customAction, boolean secret, boolean oppened
    ) {
        this.ingredients = ingredients;
        this.result = result;
        this.extraCondition = extraCondition;
        this.customAction = customAction;
        this.secret = secret;
        this.opened = oppened;
    }

    public void open(){
        this.opened = true;
    }

    public boolean tryExecute(ItemEntity self, ServerLevel serverLevel) {
        //if (!opened) return false;
        if (ingredients.isEmpty()) return false;

        ItemStack selfStack = self.getItem();

        if (!selfStack.is(ingredients.getFirst())) {
            return false;
        }

        if(extraCondition != null){
            if (!extraCondition.test(self, serverLevel)) {
                return false;
            }
        }

        AABB searchBox = self.getBoundingBox().inflate(1.0);
        List<ItemEntity> nearbyEntities = serverLevel.getEntitiesOfClass(
                ItemEntity.class,
                searchBox,
                entity -> !entity.isRemoved()
        );

        Map<ItemEntity, Integer> toConsume = new HashMap<>();
        for (Item requiredItem : ingredients) {
            boolean found = false;
            for (ItemEntity candidate : nearbyEntities) {
                int alreadyReserved = toConsume.getOrDefault(candidate, 0);
                ItemStack candidateStack = candidate.getItem();

                if (candidateStack.is(requiredItem) && candidateStack.getCount() > alreadyReserved) {
                    toConsume.put(candidate, alreadyReserved + 1);
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }

        if (customAction != null) {
            toConsume.remove(self);
            consumeItems(toConsume);
            customAction.accept(self, serverLevel);
        } else {
            consumeItems(toConsume);
            ItemEntity resultEntity = new ItemEntity(
                    serverLevel,
                    self.getX(), self.getY(), self.getZ(),
                    new ItemStack(this.result)
            );
            resultEntity.setDefaultPickUpDelay();
            serverLevel.addFreshEntity(resultEntity);
        }

        spawnEffects(self, serverLevel);
        return true;
    }

    private static void consumeItems(Map<ItemEntity, Integer> toConsume) {
        for (Map.Entry<ItemEntity, Integer> entry : toConsume.entrySet()) {
            ItemEntity entity = entry.getKey();
            int amountToShrink = entry.getValue();

            ItemStack copy = entity.getItem().copy();
            copy.shrink(amountToShrink);
            if (copy.isEmpty()) {
                entity.discard();
            } else {
                entity.setItem(copy);
            }
        }
    }

    private static void spawnEffects(ItemEntity self, ServerLevel serverLevel) {
        serverLevel.playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        serverLevel.sendParticles(
                ParticleTypes.LAVA,
                self.getX(), self.getY() + 0.25, self.getZ(),
                5, 0.2, 0.2, 0.2, 0.01
        );
    }

    private static boolean canUpgradeBacktank(ItemEntity itemEntity, ServerLevel serverLevel) {
        Holder<Enchantment> capacity = serverLevel.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(AllEnchantments.CAPACITY);
        return itemEntity.getItem().getEnchantmentLevel(capacity) == 0;
    }

    private static void upgradeBacktank(ItemEntity itemEntity, ServerLevel serverLevel) {
        Holder<Enchantment> capacity = serverLevel.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(AllEnchantments.CAPACITY);
        itemEntity.getItem().enchant(capacity, 2);

        Player player = serverLevel.getNearestPlayer(itemEntity, 10);
        if(player instanceof ServerPlayer serverPlayer){
            Breakthrough.MODERNISED_BACKTANK.execute(serverPlayer);
        }
    }

    private static boolean canModerniseBacktank(ItemEntity itemEntity, ServerLevel serverLevel) {
        Holder<Enchantment> capacity = serverLevel.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(AllEnchantments.CAPACITY);
        return itemEntity.getItem().getEnchantmentLevel(capacity) == 2;
    }

    private static void moderniseBacktank(ItemEntity itemEntity, ServerLevel serverLevel) {
        Holder<Enchantment> capacity = serverLevel.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(AllEnchantments.CAPACITY);

        itemEntity.getItem().enchant(capacity, 3);
        ItemHelper.forceEnchant(itemEntity.getItem(), serverLevel, Enchantments.PROTECTION, 1);
        ItemHelper.forceEnchant(itemEntity.getItem(), serverLevel, Enchantments.UNBREAKING, 1);

        itemEntity.getItem().set(DataComponents.CUSTOM_NAME, Component.literal("Модернизированный Бак").withStyle(ChatFormatting.AQUA));
    }

    private static boolean canEnergiseRedstone(ItemEntity itemEntity, ServerLevel serverLevel) {
        return !ItemHelper.isChargedRedstone(itemEntity.getItem(), serverLevel);
    }

    private static void energiseRedstone(ItemEntity self, ServerLevel serverLevel) {

        serverLevel.sendParticles(
                ParticleTypes.DUST_PLUME,
                self.getX(), self.getY() + 0.25, self.getZ(),
                10, 0.2, 0.2, 0.2, 0.01
        );

        ItemStack stack = new ItemStack(Items.REDSTONE);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Заряжリнный редс⍑оун").withStyle(ChatFormatting.RED));
        ItemHelper.forceEnchant(stack, serverLevel, Enchantments.DENSITY, 4);
        ItemHelper.forceEnchant(stack, serverLevel, Enchantments.EFFICIENCY, 2);

        ItemEntity resultEntity = new ItemEntity(
                serverLevel,
                self.getX(), self.getY(), self.getZ(),
                stack.copy()
        );
        resultEntity.setDefaultPickUpDelay();
        serverLevel.addFreshEntity(resultEntity);

        if(serverLevel.random.nextFloat() < 0.1f){
            Player player = serverLevel.getNearestPlayer(self, 10);
            if(player instanceof ServerPlayer serverPlayer){
                Breakthrough.GDMP_FUEL.execute(serverPlayer);
            }
        }

        self.getItem().shrink(1);
    }

    private static boolean canMakeFuelCell(ItemEntity itemEntity, ServerLevel serverLevel) {
        return ItemHelper.isChargedRedstone(itemEntity.getItem(), serverLevel);
    }

    private static void makeFuelCell(ItemEntity self, ServerLevel serverLevel) {
        serverLevel.sendParticles(
                ParticleTypes.DUST_PLUME,
                self.getX(), self.getY() + 0.25, self.getZ(),
                10, 0.2, 0.2, 0.2, 0.01
        );

        ItemStack stack = new ItemStack(Items.EXPERIENCE_BOTTLE);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Топливнリая ячейка Г.Д.М.П.").withStyle(ChatFormatting.RED));
        ItemHelper.forceEnchant(stack, serverLevel, Enchantments.DENSITY, 3);
        ItemHelper.forceEnchant(stack, serverLevel, Enchantments.EFFICIENCY, 3);
        ItemHelper.forceEnchant(stack, serverLevel, Enchantments.POWER, 1);

        ItemEntity resultEntity = new ItemEntity(
                serverLevel,
                self.getX(), self.getY(), self.getZ(),
                stack.copy()
        );
        resultEntity.setDefaultPickUpDelay();
        serverLevel.addFreshEntity(resultEntity);

        self.getItem().shrink(1);
    }

    public Item getResult() {
        return result;
    }

    public boolean isSecret() {
        return secret;
    }

    public boolean isOppened() {
        return opened;
    }
}
