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
import org.portality.sableresistantborders.systems.Structures;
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
        Structures.LANTERN.tick(self);
    }

}
