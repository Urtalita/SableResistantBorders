package org.portality.sableresistantborders.mixin;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.portality.sableresistantborders.Sableresistantborders;
import org.portality.sableresistantborders.utill.ItemHelper;
import org.portality.sableresistantborders.utill.ParticleHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SequencedGearshiftBlockEntity.class)
public class SequencedGearshiftMixin {

    //фонарь

    @Inject(at = @At("HEAD"), method = "tick")
    void entryPoint(CallbackInfo ci) {
        SequencedGearshiftBlockEntity self = (SequencedGearshiftBlockEntity) (Object) this;
        Level level = self.getLevel();
        if(!(level instanceof ServerLevel serverLevel)) return;

        BlockPos pos = self.getBlockPos();
        Vec3 center = pos.getCenter();
        Long uuid = pos.asLong();
        boolean hasSource = Sableresistantborders.field.hasStationaryPointSource(uuid);
        Vec3 worldPos = sableResistantBorders$transformIfOnContraption(center, self);

        if(!sableResistantBorders$checkStructure(serverLevel, pos)) return;

        if(!sableResistantBorders$activated(serverLevel, pos, worldPos)) {
            if(hasSource){
                Sableresistantborders.field.removeStationaryPointSource(uuid);
            }
            return;
        }

        ParticleHelper.spawnRotatingParticlesInCircle(1.5d, 0.2d, 45, 0, serverLevel, center, DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(1.5d, 0.2d, 45, 2, serverLevel, center, DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(1.5d, 0.2d, 45, 4, serverLevel, center, DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(1.5d, 0.2d, 45, 6, serverLevel, center, DustParticleOptions.REDSTONE);

        sableResistantBorders$spawnZoneParticles(serverLevel, center, 7, 4);

        if(!hasSource) Sableresistantborders.field.addStationaryPointSource(uuid, worldPos, -1, 7);
        Sableresistantborders.field.moveStationaryPointFieldSource(uuid, worldPos);
    }

    @Unique
    private Vec3 sableResistantBorders$transformIfOnContraption(Vec3 center, SequencedGearshiftBlockEntity gbe){
        SubLevel subLevel = Sable.HELPER.getContaining(gbe);
        if(subLevel == null) return center;

        return subLevel.logicalPose().transformPosition(center);
    }

    @Unique
    private boolean sableResistantBorders$activated(ServerLevel level, BlockPos pos, Vec3 transformed) {
        if (!level.hasNeighborSignal(pos)) {
            return false;
        }

        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.below(), Direction.UP);
        if (handler == null) {
            return false;
        }

        boolean shouldConsume = level.getGameTime() % 120 == 0;

        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.is(Items.REDSTONE)) {
                continue;
            }

            if (!shouldConsume) {
                return true;
            }

            ItemStack extracted = handler.extractItem(slot, 1, false);
            if (extracted.isEmpty()) {
                continue;
            }

            if (ItemHelper.isChargedRedstone(extracted, level)) {
                level.explode(null, transformed.x, transformed.y, transformed.z, 4.0F, true, Level.ExplosionInteraction.TNT);
                return false;
            }

            return true;
        }

        return false;
    }

    @Unique
    private void sableResistantBorders$spawnZoneParticles(ServerLevel serverLevel, Vec3 origin, double size, int amount){
        serverLevel.sendParticles(
                ParticleTypes.END_ROD,
                origin.x, origin.y, origin.z,
                amount,
                size, size, size,
                0.01
        );
    }

    @Unique
    private boolean sableResistantBorders$checkStructure(ServerLevel serverLevel, BlockPos origin){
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
}
