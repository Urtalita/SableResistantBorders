package org.portality.sableresistantborders.utill;

import com.simibubi.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import org.portality.sableresistantborders.systems.Breakthrough;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.portality.sableresistantborders.Sableresistantborders.distortedPlayers;
import static org.portality.sableresistantborders.Sableresistantborders.immunePlayers;

public class EntityHelper {
    public static void teleport(ServerLevel level, ServerPlayer entityLiving){
        if (!level.isClientSide) {
            for(int i = 0; i < 16; ++i) {
                double d0 = entityLiving.getX() + (entityLiving.getRandom().nextDouble() - (double)0.5F) * (double)16.0F;
                double d1 = Mth.clamp(entityLiving.getY() + (double)(entityLiving.getRandom().nextInt(16) - 8), (double)level.getMinBuildHeight(), (double)(level.getMinBuildHeight() + ((ServerLevel)level).getLogicalHeight() - 1));
                double d2 = entityLiving.getZ() + (entityLiving.getRandom().nextDouble() - (double)0.5F) * (double)16.0F;
                if (entityLiving.isPassenger()) {
                    entityLiving.stopRiding();
                }

                Vec3 vec3 = entityLiving.position();
                EntityTeleportEvent.ChorusFruit event = EventHooks.onChorusFruitTeleport(entityLiving, d0, d1, d2);

                if (event.isCanceled()) {
                    return;
                }

                if(!level.getWorldBorder().isWithinBounds(event.getTargetX(), event.getTargetZ())){
                    return;
                }

                if (entityLiving.randomTeleport(event.getTargetX(), event.getTargetY(), event.getTargetZ(), true)) {
                    level.gameEvent(GameEvent.TELEPORT, vec3, GameEvent.Context.of(entityLiving));
                    SoundSource soundsource;
                    SoundEvent soundevent;

                    soundevent = SoundEvents.CHORUS_FRUIT_TELEPORT;
                    soundsource = SoundSource.PLAYERS;

                    level.playSound((Player)null, entityLiving.getX(), entityLiving.getY(), entityLiving.getZ(), soundevent, soundsource);
                    entityLiving.resetFallDistance();
                    break;
                }
            }

            Player player = (Player) entityLiving;
            player.resetCurrentImpulseContext();
        }
    }

    public static void transformItem(ServerPlayer serverPlayer, ItemEntity itemEntity, Item startItem, Item endItem){
        if(itemEntity.getItem().getItem() == startItem){

            Vec3 end = itemEntity.position();
            Vec3 start = serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 4 * 3, 0);

            ParticleHelper.drawMovingLineBetweenPoints(start, end, 5, serverPlayer.serverLevel(), ParticleTypes.DRAGON_BREATH);

            if(itemEntity.getAge() > 40 * itemEntity.getItem().getCount()){
                itemEntity.setItem(new ItemStack(endItem, itemEntity.getItem().getCount()));

                if(startItem == Items.REDSTONE){
                    Breakthrough.CHARGED_REDSTONE.execute(serverPlayer);
                }
            }
        }
    }

    public static List<ServerPlayer> getPlayersInRadius(ServerLevel level, Vec3 center, double radius) {
        AABB area = AABB.ofSize(center, radius * 2, radius * 2, radius * 2);

        TargetingConditions conditions = TargetingConditions.forNonCombat().range(radius);
        List<Player> players = level.getNearbyPlayers(conditions, null, area).stream()
                .filter(player -> player.distanceToSqr(center) <= radius * radius)
                .toList();

        ArrayList<ServerPlayer> serverPlayers = new ArrayList<>();
        for(Player player : players){
            if(player instanceof ServerPlayer serverPlayer) serverPlayers.add(serverPlayer);
        }

        return serverPlayers;
    }

    public static List<ItemEntity> getItemsInRadius(ServerLevel level, Vec3 center, double radius) {
        AABB searchBox = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );

        return level.getEntitiesOfClass(ItemEntity.class, searchBox);
    }

    public static boolean isProtected(ServerPlayer player){
        ItemStack stack = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);

        boolean hasTank = AllItems.COPPER_BACKTANK.isIn(stack) || AllItems.NETHERITE_BACKTANK.isIn(stack);
        boolean hasDivingMask = AllItems.NETHERITE_DIVING_HELMET.isIn(head) || AllItems.COPPER_DIVING_HELMET.isIn(head);

        return hasTank && hasDivingMask;
    }

    public static boolean isDistorted(UUID uuid){
        if(uuid == null) return false;
        String name = distortedPlayers.get(uuid);
        return name != null;
    }

    public static boolean isDistorted(ServerPlayer player){
        return isDistorted(player.getUUID());
    }

    public static boolean isImmune(UUID uuid){
        if(uuid == null) return false;
        String name = immunePlayers.get(uuid);
        return name != null;
    }

    public static boolean isImmune(ServerPlayer player){
        return isDistorted(player.getUUID());
    }

    public static boolean isInYLKP(ServerPlayer serverPlayer){
        BlockState state = serverPlayer.getBlockStateOn();
        if(!state.is(Blocks.REDSTONE_BLOCK)) return false;

        BlockPos pos = serverPlayer.getOnPos().above();
        for(Direction dir : Direction.values()){
            if(dir.getAxis() == Direction.Axis.Y) continue;

            BlockPos lever = pos.relative(dir, 3);
            int signal = serverPlayer.level().getBestNeighborSignal(lever);
            if(signal == 0) return false;

            Direction anotherDir = dir.getClockWise();
            BlockPos cObsPos = pos.relative(dir, 2).relative(anotherDir, 2);
            BlockState cObsState = serverPlayer.level().getBlockState(cObsPos);

            if(!cObsState.is(Blocks.CRYING_OBSIDIAN)) return false;
        }

        return true;
    }

    public static int getYLKPPower(ServerPlayer serverPlayer){
        BlockState state = serverPlayer.getBlockStateOn();
        if(!state.is(Blocks.REDSTONE_BLOCK)) return 1;

        BlockPos pos = serverPlayer.getOnPos().above();
        for(Direction dir : Direction.values()){
            if(dir.getAxis() == Direction.Axis.Y) continue;

            BlockPos lever = pos.relative(dir, 3);
            return serverPlayer.level().getBestNeighborSignal(lever);
        }

        return 1;
    }

    public static HashSet<Integer> testedValues = new HashSet<>();

    public static void handleYLKP(ServerPlayer serverPlayer){
        int ylkpPower = getYLKPPower(serverPlayer);

        if(!serverPlayer.hasEffect(MobEffects.CONFUSION)){
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 30, (int) Math.ceil(ylkpPower / 5)));
            return;
        }

        ParticleHelper.spawnRotatingParticlesInCircle(2, 0, 90 / 15d * ylkpPower,
                serverPlayer.serverLevel(), serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 2, 0), ParticleTypes.END_ROD);

        if(serverPlayer.getEffect(MobEffects.CONFUSION) == null) return;
        int durationS = serverPlayer.getEffect(MobEffects.CONFUSION).getDuration() / 20;

        if(durationS < 25){
            ParticleHelper.spawnRotatingParticlesInCircle(1.6, 0, -90 / 15d * ylkpPower,
                    serverPlayer.serverLevel(), serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 2, 0), ParticleTypes.DRAGON_BREATH);
        }

        if(durationS < 20){
            ParticleHelper.spawnRotatingParticlesInCircle(1.2, 0, 90 / 15d * ylkpPower,
                    serverPlayer.serverLevel(), serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 2, 0), ParticleTypes.END_ROD);
        }

        if(durationS < 15){
            ParticleHelper.spawnRotatingParticlesInCircle(0.8, 0, -90 / 15d * ylkpPower,
                    serverPlayer.serverLevel(), serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 2, 0), ParticleTypes.DRAGON_BREATH);
        }

        if(durationS < 10){
            ParticleHelper.spawnRotatingParticlesInCircle(0.4, 0, 90 / 15d * ylkpPower,
                    serverPlayer.serverLevel(), serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 2, 0), ParticleTypes.END_ROD);
        }

        if(durationS > 1){return;}

        if(ylkpPower > 12){
            tpRandomInBounds(serverPlayer);

            serverPlayer.serverLevel().explode(
                    serverPlayer,
                    serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                    15 - ylkpPower + 1,
                    true,
                    Level.ExplosionInteraction.TNT
            );

            testedValues.add(15);
        } else if(ylkpPower > 5) {
            teleport(serverPlayer.serverLevel(), serverPlayer);
            testedValues.add(7);
        } else {
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400));
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 400));
            testedValues.add(1);
        }

        if(testedValues.size() == 3){
            Breakthrough.YLKP2.execute(serverPlayer);
        }
    }

    public static void tpRandomInBounds(ServerPlayer serverPlayer){
        SoundEvent soundevent = SoundEvents.CHORUS_FRUIT_TELEPORT;
        SoundSource soundsource = SoundSource.PLAYERS;
        serverPlayer.serverLevel().gameEvent(GameEvent.TELEPORT, serverPlayer.position(), GameEvent.Context.of(serverPlayer));

        serverPlayer.serverLevel().playSound((Player)null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(), soundevent, soundsource);
        serverPlayer.resetFallDistance();

        serverPlayer.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400));
        serverPlayer.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400));

        BlockPos randomPos = getRandomPosInBorder(serverPlayer.serverLevel());
        serverPlayer.teleportTo(randomPos.getX(), randomPos.getY(), randomPos.getZ());
    }

    public static BlockPos getRandomPosInBorder(ServerLevel level) {
        WorldBorder border = level.getWorldBorder();
        RandomSource random = level.getRandom();

        int minX = Mth.floor(border.getMinX());
        int maxX = Mth.floor(border.getMaxX());
        int minZ = Mth.floor(border.getMinZ());
        int maxZ = Mth.floor(border.getMaxZ());

        if (minX >= maxX) maxX = minX + 1;
        if (minZ >= maxZ) maxZ = minZ + 1;

        int x = Mth.randomBetweenInclusive(random, minX, maxX - 1);
        int z = Mth.randomBetweenInclusive(random, minZ, maxZ - 1);

        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 100;

        return new BlockPos(x, y, z);
    }

    @Nullable
    public static ServerPlayer getPlayerByName(ServerLevel level, String playerName) {
        return level.getServer().getPlayerList().getPlayerByName(playerName);
    }

    //работает с sable
    public static boolean hasRoofAbove(Player player, double checkDistance) {
        Level level = player.level();
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(0, checkDistance, 0);

        BlockHitResult result = level.clip(new ClipContext(
                start,
                end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));

        return result.getType() != HitResult.Type.MISS;
    }
}
