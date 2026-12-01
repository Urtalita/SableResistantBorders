package org.portality.sableresistantborders.mixin;

import com.simibubi.create.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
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

@Mixin(ElevatorPulleyBlockEntity.class)
public class ElevatorPulleyBlockEntityMixin {

    //улучшенный фонарь(недоделан)

    @Inject(at = @At("HEAD"), method = "tick")
    void entryPoint(CallbackInfo ci) {
        ElevatorPulleyBlockEntity self = (ElevatorPulleyBlockEntity) (Object) this;
        Level level = self.getLevel();
        if(!(level instanceof ServerLevel serverLevel)) return;

        BlockPos pos = self.getBlockPos();
        Vec3 center = pos.getCenter();
        Long uuid = pos.asLong();

        boolean hasSource = Sableresistantborders.field.hasStationaryPointSource(uuid);
        Vec3 worldPos = sableResistantBorders$transformIfOnContraption(center, self);

        if(!sableResistantBorders$checkStructure(serverLevel, pos)) return;

        if(!sableResistantBorders$activated(serverLevel, pos)) {
            if(hasSource){
                Sableresistantborders.field.removeStationaryPointSource(uuid);
            }
            return;
        }

        ParticleHelper.spawnRotatingParticlesInCircle(2.5d, 0.2d, 22.5, 0, serverLevel, center.subtract(new Vec3(0, 1, 0)), DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(2.5d, 0.2d, 22.5, 2, serverLevel, center.subtract(new Vec3(0, 1, 0)), DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(2.5d, 0.2d, 22.5, 4, serverLevel, center.subtract(new Vec3(0, 1, 0)), DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(2.5d, 0.2d, 22.5, 6, serverLevel, center.subtract(new Vec3(0, 1, 0)), DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(2.5d, 0.2d, 22.5, 8, serverLevel, center.subtract(new Vec3(0, 1, 0)), DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(2.5d, 0.2d, 22.5, 10, serverLevel, center.subtract(new Vec3(0, 1, 0)), DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(2.5d, 0.2d, 22.5, 12, serverLevel, center.subtract(new Vec3(0, 1, 0)), DustParticleOptions.REDSTONE);
        ParticleHelper.spawnRotatingParticlesInCircle(2.5d, 0.2d, 22.5, 14, serverLevel, center.subtract(new Vec3(0, 1, 0)), DustParticleOptions.REDSTONE);

        sableResistantBorders$spawnZoneParticles(serverLevel, center, 10, 4);

        if(!hasSource) Sableresistantborders.field.addStationaryPointSource(uuid, worldPos, -3, 10);
        Sableresistantborders.field.moveStationaryPointFieldSource(uuid, worldPos);
    }

    @Unique
    private Vec3 sableResistantBorders$transformIfOnContraption(Vec3 center, ElevatorPulleyBlockEntity gbe){
        SubLevel subLevel = Sable.HELPER.getContaining(gbe);
        if(subLevel == null) return center;

        return subLevel.logicalPose().transformPosition(center);
    }

    @Unique
    private boolean sableResistantBorders$activated(ServerLevel level, BlockPos pos) {
        if (!level.hasNeighborSignal(pos)) {
            return false;
        }
        return true;

        /*

        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.below(2), Direction.UP);
        if (handler == null) {
            return false;
        }

        boolean shouldConsume = level.getGameTime() % (20 * 30) == 0;

        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.is(Items.REDSTONE) || !stack.is(Items.QUARTZ)) {
                continue;
            }

            if (!shouldConsume) {
                return true;
            }

            ItemStack extracted = handler.extractItem(slot, 1, false);
            if (extracted.isEmpty()) {
                continue;
            }

            return ItemHelper.isChargedRedstone(extracted, level) || stack.is(Items.QUARTZ);
        }

        return false;

         */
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
        return true;
        /*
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

         */
    }
}
