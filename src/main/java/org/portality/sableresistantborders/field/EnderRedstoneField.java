package org.portality.sableresistantborders.field;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.portality.sableresistantborders.utill.EntityHelper;
import org.portality.sableresistantborders.utill.ItemHelper;
import org.portality.sableresistantborders.utill.ParticleHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.portality.sableresistantborders.utill.ComponentHelper.prepareComponent;
import static org.portality.sableresistantborders.utill.ComponentHelper.prepareNumberForComponent;
import static org.portality.sableresistantborders.utill.EntityHelper.*;

public class EnderRedstoneField {
    private static final double range = 120;

    private final double maxIntencity;
    private final double minIntencity;

    private final double factor;

    private double intencity = 1.5;
    private RandomSource source = RandomSource.createNewThreadLocalInstance();

    private double targetIntencity = 2;

    private HashMap<UUID, Double> portalDistortionMap = new HashMap<>();

    private HashMap<UUID, PointFieldSource> pointFieldSources = new HashMap<>();
    private HashMap<Long, PointFieldSource> stationaryPointFieldSources = new HashMap<>();

    public EnderRedstoneField(double maxIntencity, double minIntencity){
        this.maxIntencity = maxIntencity;
        this.minIntencity = minIntencity;

        this.factor = 0.2 / (maxIntencity / range);
    }

    private void intencityRandomStep(ServerLevel serverLevel){
        double range = maxIntencity - minIntencity;

        if(serverLevel.getGameTime() % 260 == 0){
            targetIntencity = source.nextFloat() * range + minIntencity;
        }

        double step = range / 100;

        float direction;

        if(intencity > targetIntencity){
            direction = source.nextFloat() - 0.56f;
        } else {
            direction = source.nextFloat() - 0.44f;
        }
        double finalStep = direction * step;

        intencity = Mth.clamp(intencity + finalStep, minIntencity, maxIntencity);
    }

    public double getDistanceToWorldBorder(ServerLevel serverLevel, double x, double z){
        return Math.abs(serverLevel.getWorldBorder().getDistanceToBorder(x, z));
    }

    private boolean isOutsideWorldBorder(ServerLevel serverLevel, double x, double z){
        return !serverLevel.getWorldBorder().isWithinBounds(x, z);
    }

    private Vec3 getOppositeWbDirection(ServerLevel serverLevel, double x, double z){
        double shiftedX = x - serverLevel.getWorldBorder().getCenterX();
        double shiftedZ = z - serverLevel.getWorldBorder().getCenterZ();

        double px = 0;
        double pz = 0;

        if(Math.abs(shiftedX) > shiftedZ && shiftedX > 0) px = -1;
        if(Math.abs(shiftedX) > shiftedZ && shiftedX < 0) px = 1;

        if(Math.abs(shiftedZ) > shiftedX && shiftedZ > 0) pz = -1;
        if(Math.abs(shiftedZ) > shiftedX && shiftedZ < 0) pz = 1;

        return new Vec3(px, 0, pz);
    }

    public Vec3 getWbDirection(ServerLevel serverLevel, double x, double z){
        Vec3 opposite = getOppositeWbDirection(serverLevel, x, z);
        return new Vec3(-opposite.x, -opposite.y, -opposite.z);
    }

    public double getIntensityAtFromWb(ServerLevel serverLevel , double x, double z){
        double distance = getDistanceToWorldBorder(serverLevel, x, z);
        distance = Math.max(distance, 1);

        if(Double.isNaN(Math.sqrt(distance))) return 0;
        if(Double.isInfinite(Math.sqrt(distance))) return 0;
        if(isOutsideWorldBorder(serverLevel, x, z)) return intencity;
        if(distance > range) return 0;

        return intencity / Math.pow(distance, 0.7324);
    }

    public double getIntensityFromPointSources(Vec3 pos){
        double resultingIntensity = 0;
        for(PointFieldSource pointFieldSource : pointFieldSources.values()){
            resultingIntensity += pointFieldSource.getIntensityAt(pos);
        }
        for(PointFieldSource pointFieldSource : stationaryPointFieldSources.values()){
            resultingIntensity += pointFieldSource.getIntensityAt(pos);
        }
        return resultingIntensity;
    }

    public double getIntensityFromStationaryPointSources(Vec3 pos){
        double resultingIntensity = 0;
        for(PointFieldSource pointFieldSource : stationaryPointFieldSources.values()){
            resultingIntensity += pointFieldSource.getIntensityAt(pos);
        }
        return resultingIntensity;
    }

    public double getIntensityFromPointSourcesExcluding(Vec3 pos, UUID uuid){
        double resultingIntensity = 0;
        for(Map.Entry<UUID, PointFieldSource> pointFieldSources : pointFieldSources.entrySet()){
            if(pointFieldSources.getKey().equals(uuid)) continue;
            resultingIntensity += pointFieldSources.getValue().getIntensityAt(pos);
        }
        for(Map.Entry<Long, PointFieldSource> pointFieldSources : stationaryPointFieldSources.entrySet()){
            resultingIntensity += pointFieldSources.getValue().getIntensityAt(pos);
        }
        return resultingIntensity;
    }

    public boolean hasFieldAt(ServerLevel serverLevel , Vec3 vec3, boolean distorted){
        double intensity = getIntensityAt(serverLevel, vec3, distorted);
        return !(intensity < 0.001);
    }

    public double getIntensityAt(ServerLevel serverLevel, Vec3 vec3, boolean distorted){
        if(distorted) return getIntensityAtFromWb(serverLevel, vec3.x, vec3.z) + getIntensityFromStationaryPointSources(vec3);
        return getIntensityFromPointSources(vec3) + getIntensityAtFromWb(serverLevel, vec3.x, vec3.z);
    }

    public double getIntensityAtExcluding(ServerLevel serverLevel, Vec3 vec3, boolean distorted, UUID uuid){
        if(distorted) return getIntensityAtFromWb(serverLevel, vec3.x, vec3.z);
        return getIntensityFromPointSourcesExcluding(vec3, uuid) + getIntensityAtFromWb(serverLevel, vec3.x, vec3.z);
    }

    public void removePortalDistortion(ServerPlayer player){
        if(!portalDistortionMap.containsKey(player.getUUID())){
            return;
        }

        Double value = portalDistortionMap.get(player.getUUID());
        value -= 1d / 60d / 20d / 3d;

        portalDistortionMap.put(player.getUUID(), value);
        if(value <= 0) portalDistortionMap.remove(player.getUUID());
    }

    public void tick(ServerLevel level){
        intencityRandomStep(level);

        for (ServerPlayer serverPlayer : level.players()){

            UUID uuid = serverPlayer.getUUID();

            boolean distorted = isDistorted(uuid);
            boolean immune = isImmune(uuid);

            if(distorted)
                handleDistortedPlayer(serverPlayer);
            if(immune)
                handleImmunePlayer(serverPlayer);

            movePointFieldSource(serverPlayer);

            ItemStack itemInHand = serverPlayer.getMainHandItem();
            if(ItemHelper.isChargedRedstone(itemInHand, serverPlayer.serverLevel())){
                ParticleHelper.spawnRotatingParticlesInCircle(1.5, 0, 60,
                        serverPlayer.serverLevel(), serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 2, 0), DustParticleOptions.REDSTONE);
            }

            if(!hasFieldAt(level, serverPlayer.position(), distorted)) {
                removePortalDistortion(serverPlayer);
                continue;
            }

            double intensity = getIntensityAt(level, serverPlayer.position(), distorted);

            if(handleBackTank(serverPlayer)) continue;

            if(!portalDistortionMap.containsKey(serverPlayer.getUUID())){
                portalDistortionMap.put(serverPlayer.getUUID(), 0d);
                continue;
            }

            Double value = portalDistortionMap.get(serverPlayer.getUUID());
            value = Math.min(value + (intensity * intensity) / 200, 1);
            if(immune) value /= 2;

            portalDistortionMap.put(serverPlayer.getUUID(), value);
            serverPlayer.sendSystemMessage(Component.literal("Напряжённость поля: " + prepareNumberForComponent(intensity) +
                    " ↸╎ᓭℸ\uD835\uDE79∷ℸ╎\uD835\uDE79リ: ").append(prepareComponent(value)), true);

            if(isOutsideWorldBorder(serverPlayer.serverLevel(), serverPlayer.getX(), serverPlayer.getZ()) &&
                    getDistanceToWorldBorder(serverPlayer.serverLevel(), serverPlayer.getX(), serverPlayer.getZ()) > 50 && value > 0.5){
                EntityHelper.tpRandomInBounds(serverPlayer);
            }
        }

        for(Map.Entry<UUID, Double> entry : portalDistortionMap.entrySet()){
            Entity entity = level.getEntity(entry.getKey());
            boolean distorted = isDistorted(entry.getKey());

            if(!(entity instanceof ServerPlayer serverPlayer)) continue;

            if(!hasFieldAt(level, serverPlayer.position(), distorted)) {
                serverPlayer.sendSystemMessage(Component.literal("↸╎ᓭℸ\uD835\uDE79∷ℸ╎\uD835\uDE79リ: ").append(prepareComponent(entry.getValue())), true);
            }

            handlePortalDistortion(serverPlayer, level);
        }
    }

    public void handleImmunePlayer(ServerPlayer serverPlayer){
        if(getIntensityAtExcluding(serverPlayer.serverLevel(), serverPlayer.position(), false, serverPlayer.getUUID()) > 0.001){
            ParticleHelper.spawnRotatingParticlesInCircle(2, 0, 90,
                    serverPlayer.serverLevel(), serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 2, 0), ParticleTypes.END_ROD);
        }

        List<ServerPlayer> players = getPlayersInRadius(serverPlayer.serverLevel(), serverPlayer.position(), 2);

        for(Player player : players){
            if(player == null) continue;
            if(player == serverPlayer) continue;
            if(!(player instanceof ServerPlayer anotherPlayer)) continue;

            if(EntityHelper.isDistorted(anotherPlayer)){
                EntityHelper.teleport(anotherPlayer.serverLevel(), anotherPlayer);
                anotherPlayer.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 50, 2));
                anotherPlayer.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 1));
            }
        }
    }

    public void handleDistortedPlayer(ServerPlayer serverPlayer){
        BlockState state = serverPlayer.level().getBlockState(serverPlayer.blockPosition());
        if(state.is(Blocks.WATER)){
            if(!serverPlayer.hasEffect(MobEffects.CONFUSION)){
                serverPlayer.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 150, 1, false , false, false));
            }
        }

        if(EntityHelper.isInYLKP(serverPlayer)) EntityHelper.handleYLKP(serverPlayer);

        ItemStack itemInHand = serverPlayer.getMainHandItem();
        if(ItemHelper.isChargedRedstone(itemInHand, serverPlayer.serverLevel())){
            serverPlayer.drop(itemInHand.copy(), false, true);
            itemInHand.setCount(0);
            teleport(serverPlayer.serverLevel(), serverPlayer);
        }

        if(serverPlayer.level().getGameTime() % 4 != 0) return;

        List<ServerPlayer> players = getPlayersInRadius(serverPlayer.serverLevel(), serverPlayer.position(), 3);
        List<ItemEntity> items = getItemsInRadius(serverPlayer.serverLevel(), serverPlayer.position(), 3);

        for(Player player : players){
            if(player == null) continue;
            if(player == serverPlayer) continue;

            Vec3 end = player.position().add(0, serverPlayer.getEyeHeight() / 2, 0);
            Vec3 start = serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 2, 0);

            ParticleHelper.drawMovingLineBetweenPoints(start, end, 5, serverPlayer.serverLevel(), ParticleTypes.DRAGON_BREATH);

            if(player instanceof ServerPlayer serverPlayer1){
                if(isDistorted(serverPlayer1)){
                    ParticleHelper.spawnRotatingParticlesInCircle(2, 0, 90,
                            serverPlayer1.serverLevel(), serverPlayer1.position().add(0, serverPlayer1.getEyeHeight() / 2, 0), ParticleTypes.DRAGON_BREATH);
                }
            }
        }

        for(ItemEntity itemEntity : items){
            EntityHelper.transformItem(serverPlayer, itemEntity, Items.REDSTONE, Items.LAPIS_LAZULI);
            EntityHelper.transformItem(serverPlayer, itemEntity, Items.GRASS_BLOCK, Items.DIRT_PATH);
            EntityHelper.transformItem(serverPlayer, itemEntity, Items.OAK_WOOD, Items.CHARCOAL);
            EntityHelper.transformItem(serverPlayer, itemEntity, AllItems.BRASS_INGOT.get(), AllItems.EXP_NUGGET.get());

            EntityHelper.transformItem(serverPlayer, itemEntity, Items.OBSIDIAN, Items.CRYING_OBSIDIAN);
            EntityHelper.transformItem(serverPlayer, itemEntity, Items.DIORITE, Items.DEEPSLATE);
        }
    }

    private boolean handleBackTank(ServerPlayer player){
        if(!isProtected(player)) return false;

        ItemStack backTank = player.getItemBySlot(EquipmentSlot.CHEST);
        double air = backTank.getOrDefault(AllDataComponents.BACKTANK_AIR, 0);

        double localIntensity = getIntensityAt(player.serverLevel(), player.position(), isDistorted(player.getUUID()));
        double requiredAir = localIntensity / 40;

        air -= requiredAir / 3;
        if(air <= 0) return false;

        backTank.set(AllDataComponents.BACKTANK_AIR, (int) air);

        player.sendSystemMessage(Component.literal("Расход воздуха: " + prepareNumberForComponent(requiredAir * 100) + " мб/т"), true);

        return true;
    }

    private void handlePortalDistortion(ServerPlayer serverPlayer, ServerLevel serverLevel){
        if(serverPlayer.isSpectator()) return;

        Double distortion = portalDistortionMap.get(serverPlayer.getUUID());
        if(serverPlayer.isCreative()) return;
        if(distortion == null) return;

        int timeBetweenTeleports = 1000;
        timeBetweenTeleports = (int) Math.max(timeBetweenTeleports * (1 - distortion) , 100);

        if(serverLevel.getGameTime() % Math.max(timeBetweenTeleports, 1) == 0){
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 2));
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 1));
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 1));
            teleport(serverLevel, serverPlayer);
        }

        serverLevel.sendParticles(
                ParticleTypes.DRAGON_BREATH,
                serverPlayer.getX(), serverPlayer.getY() + serverPlayer.getEyeHeight() / 2, serverPlayer.getZ(),
                (int) (3 * distortion),
                0.5, 0.5, 0.5,
                0.02 * (distortion * 2)
        );

        if(distortion > 0.4 && serverLevel.getGameTime() % 5 == 0){
            BlockPos center = serverPlayer.blockPosition();
            Iterable<BlockPos> blockPoses = BlockPos.betweenClosed(
                    center.offset(-2, -2, -2),
                    center.offset(2, 2, 2)
            );

            for (BlockPos mutablePos : blockPoses) {
                BlockPos pos = mutablePos.immutable();

                if (serverLevel.isInWorldBounds(pos)) {
                    BlockState state = serverLevel.getBlockState(pos);
                    if (state.hasProperty(BlockStateProperties.POWERED)) {
                        BlockState newState = state.cycle(BlockStateProperties.POWERED);
                        serverLevel.setBlock(pos, newState, Block.UPDATE_ALL);
                    }

                    if (state.hasProperty(BlockStateProperties.LIT)) {
                        BlockState newState = state.cycle(BlockStateProperties.LIT);
                        serverLevel.setBlock(pos, newState, Block.UPDATE_ALL);
                    }

                    if (state.hasProperty(BlockStateProperties.POWER)) {
                        BlockState newState = state.setValue(BlockStateProperties.POWER, source.nextInt(0, 15));
                        serverLevel.setBlock(pos, newState, Block.UPDATE_ALL);
                    }
                }
            }
        }
    }

    private void movePointFieldSource(ServerPlayer serverPlayer){
        PointFieldSource pointFieldSource = pointFieldSources.get(serverPlayer.getUUID());
        if(pointFieldSource != null){
            pointFieldSource.setPosition(serverPlayer.position());
        }
    }

    public void addPointSource(UUID uuid, Vec3 position, double intensity){
        pointFieldSources.put(uuid, new PointFieldSource(position, intensity));
    }

    public void removePointSource(UUID uuid){
        pointFieldSources.remove(uuid);
    }

    public void addPointSource(UUID uuid, Vec3 position, double strength, double radius) {
        pointFieldSources.put(uuid, new PointFieldSource(position, strength, radius));
    }

    public void moveStationaryPointFieldSource(Long name, Vec3 pos){
        PointFieldSource pointFieldSource = stationaryPointFieldSources.get(name);
        if(pointFieldSource != null){
            pointFieldSource.setPosition(pos);
        }
    }

    public void addStationaryPointSource(Long uuid, Vec3 position, double intensity){
        stationaryPointFieldSources.put(uuid, new PointFieldSource(position, intensity));
    }

    public void removeStationaryPointSource(Long uuid){
        stationaryPointFieldSources.remove(uuid);
    }

    public void addStationaryPointSource(Long uuid, Vec3 position, double strength, double radius) {
        stationaryPointFieldSources.put(uuid, new PointFieldSource(position, strength, radius));
    }

    public boolean hasStationaryPointSource(Long uuid){
        return stationaryPointFieldSources.containsKey(uuid);
    }
}
