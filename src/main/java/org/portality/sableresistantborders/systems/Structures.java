package org.portality.sableresistantborders.systems;

import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.apache.logging.log4j.util.TriConsumer;
import org.portality.sableresistantborders.Sableresistantborders;
import org.portality.sableresistantborders.utill.ItemHelper;
import org.portality.sableresistantborders.utill.ParticleHelper;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

public enum Structures {
    LANTERN(Structures::checkLanternStructure, Structures::lanternAction)

    ;
    private final BiPredicate<BlockPos, ServerLevel> checkStructure;
    private final TriConsumer<BlockPos, ServerLevel, Vec3> action;

    Structures(BiPredicate<BlockPos, ServerLevel> checkStructure, TriConsumer<BlockPos, ServerLevel, Vec3> action){
        this.checkStructure = checkStructure;
        this.action = action;
    }

    public void tick(BlockEntity blockEntity){
        if(!(blockEntity.getLevel() instanceof ServerLevel serverLevel)) return;

        BlockPos pos = blockEntity.getBlockPos();
        if(!this.checkStructure.test(pos, serverLevel)) return;

        Vec3 worldPos = transformIfOnContraption(pos.getCenter(), blockEntity);
        this.action.accept(pos, serverLevel, worldPos);
    }

    private static boolean checkLanternStructure(BlockPos origin, ServerLevel serverLevel){
        BlockPos magnet = origin.above();
        BlockPos barrel = origin.below();
        BlockPos obsidian = origin.below(2);

        if(!serverLevel.getBlockState(obsidian).is(Blocks.CRYING_OBSIDIAN)) return false;
        if(!serverLevel.getBlockState(barrel).is(Blocks.BARREL)) return false;
        if(serverLevel.getBlockState(magnet).is(Blocks.AIR)) return false;

        for(Direction dir : Direction.values()){
            if(dir.getAxis() == Direction.Axis.Y) continue;
            if(!serverLevel.getBlockState(origin.relative(dir)).is(Blocks.LIGHTNING_ROD)) return false;
        }

        return true;
    }

    private static void lanternAction(BlockPos pos, ServerLevel serverLevel, Vec3 worldPos){
        Long uuid = pos.asLong();
        boolean hasSource = Sableresistantborders.field.hasStationaryPointSource(uuid);

        if(!lanternConsume(serverLevel, pos, worldPos)) {
            if(hasSource){
                Sableresistantborders.field.removeStationaryPointSource(uuid);
            }
            return;
        }

        ParticleHelper.spawnRotatingParticlesInCircle(1.5d, 0.2d, 45, 0, serverLevel, worldPos, DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(1.5d, 0.2d, 45, 2, serverLevel, worldPos, DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(1.5d, 0.2d, 45, 4, serverLevel, worldPos, DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(1.5d, 0.2d, 45, 6, serverLevel, worldPos, DustParticleOptions.REDSTONE);

        spawnZoneParticles(serverLevel, worldPos, 7, 4);

        if(!hasSource) Sableresistantborders.field.addStationaryPointSource(uuid, worldPos, -1, 7);
        Sableresistantborders.field.moveStationaryPointFieldSource(uuid, worldPos);
    }

    private static boolean lanternConsume(ServerLevel level, BlockPos pos, Vec3 transformed) {
        if (!level.hasNeighborSignal(pos)) {
            return false;
        }

        boolean shouldConsume = level.getGameTime() % 120 == 0;

        if(hasChargedRedstone(level, pos.below(), shouldConsume)){
            level.explode(null, transformed.x, transformed.y, transformed.z, 4.0F, true, Level.ExplosionInteraction.TNT);
            return false;
        }

        return hasItem(level, pos.below(), Items.REDSTONE, shouldConsume);
    }

    private static boolean hasItem(ServerLevel level, BlockPos pos, Item item, boolean consume){
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        if (handler == null) {
            return false;
        }

        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.is(item)) {
                continue;
            }

            if (!consume) {
                return true;
            }

            ItemStack extracted = handler.extractItem(slot, 1, false);
            if (extracted.isEmpty()) {
                continue;
            }

            return true;
        }

        return false;
    }

    private static boolean hasChargedRedstone(ServerLevel level, BlockPos pos, boolean consume){
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        if (handler == null) {
            return false;
        }

        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!ItemHelper.isChargedRedstone(stack, level)) {
                continue;
            }

            if (!consume) {
                return true;
            }

            ItemStack extracted = handler.extractItem(slot, 1, false);
            if (extracted.isEmpty()) {
                continue;
            }

            return true;
        }

        return false;
    }

    private static void spawnZoneParticles(ServerLevel serverLevel, Vec3 origin, double size, int amount){
        serverLevel.sendParticles(
                ParticleTypes.END_ROD,
                origin.x, origin.y, origin.z,
                amount,
                size, size, size,
                0.01
        );
    }

    @Unique
    private Vec3 transformIfOnContraption(Vec3 center, BlockEntity be){
        SubLevel subLevel = Sable.HELPER.getContaining(be);
        if(subLevel == null) return center;

        return subLevel.logicalPose().transformPosition(center);
    }
}
