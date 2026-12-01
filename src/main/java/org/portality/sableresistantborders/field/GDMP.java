package org.portality.sableresistantborders.field;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.bossevents.CustomBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.*;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.portality.sableresistantborders.Sableresistantborders;
import org.portality.sableresistantborders.utill.EntityHelper;
import org.portality.sableresistantborders.utill.ItemHelper;
import org.portality.sableresistantborders.utill.ParticleHelper;

import java.util.*;

public class GDMP {
    private static final int RADIUS = 80;
    private static final int PLAYERS_REQUIRED = 4;

    final BlockPos center;
    final BlockPos lever;
    final BlockPos analogLever;
    final BlockPos barrel;

    private final CustomBossEvent bossEvent;
    private ServerScoreboard scoreboard;
    private PlayerTeam team;
    private Objective objective;
    private MutableComponent messageToPersonal = Component.literal("");

    public GDMPState currentState = GDMPState.READY_TO_START;
    private GDMPWorldBorderEffect effect = new GDMPWorldBorderEffect();

    private int ticksActive;
    private double currentProggres = 0;
    private boolean started = false;

    private double speedFactor = 1;
    private double generatedField = 0;
    private double fuelConsumption = 0;
    private double wear = 0;

    public boolean modulatorInstalled = true;

    public GDMP(BlockPos center, BlockPos lever, BlockPos analogLever, BlockPos barrel) {
        this.center = center;
        this.lever = lever;
        this.analogLever = analogLever;
        this.barrel = barrel;

        this.bossEvent = new CustomBossEvent(
                ResourceLocation.fromNamespaceAndPath(Sableresistantborders.MODID, "gdmp_" + center.asLong()),
                Component.literal("Г.Д.М.П. Персонал: 0/" + PLAYERS_REQUIRED)
        );
        this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
        this.bossEvent.setOverlay(BossEvent.BossBarOverlay.PROGRESS);
        this.bossEvent.setVisible(true);
    }

    public ChunkPos getChunkPos(){
        return new ChunkPos(center);
    }

    public void load(ServerLevel serverLevel) {
        this.scoreboard = serverLevel.getScoreboard();

        String teamName = "gdmp_team";
        PlayerTeam existingTeam = this.scoreboard.getPlayerTeam(teamName);

        if (existingTeam != null) {
            this.scoreboard.removePlayerTeam(existingTeam);
        }

        this.team = this.scoreboard.addPlayerTeam(teamName);
        this.team.setDisplayName(Component.literal("gdmp team"));
        this.team.setColor(ChatFormatting.AQUA);
        this.team.setPlayerPrefix(Component.literal("Персонал [Г.Д.М.П.] "));

        String objectiveName = "magnet_field";
        Objective existingObjective = this.scoreboard.getObjective(objectiveName);
        if (existingObjective != null) {
            this.scoreboard.removeObjective(existingObjective);
        }

        this.objective = this.scoreboard.addObjective(
                objectiveName,
                ObjectiveCriteria.DUMMY,
                Component.literal("Г.Д.М.П").withStyle(ChatFormatting.RED),
                ObjectiveCriteria.RenderType.INTEGER,
                true,
                null
        );

        getDisplaySlot();
        updateMagnetField(0);
        updateWear(0);
        updateFuelConsumption(0);
        updatePersonalEfficiency(0);
        updateWorldBorderEfficiency(1850);

        this.bossEvent.setVisible(true);
        this.updatePlayers(serverLevel);
    }


    public void tick(ServerLevel level) {
        effect.updateState(currentState);
        updateWorldBorderEfficiency((int) level.getWorldBorder().getSize());

        if (!this.bossEvent.isVisible()) return;

        if (++this.ticksActive % 5 == 0) {
            this.updatePlayers(level);
        }

        for (ServerPlayer player : getPersonal(level)) {
            player.sendSystemMessage(messageToPersonal, true);
        }

        if(!currentState.isSetup()){
            messageToPersonal = Component.literal(currentState.getTitle());
            started = started(level);

            if(started && currentState == GDMPState.READY_TO_START){
                if(hasFuel(level) || hasGDMPFuel(level)){
                    currentState = GDMPState.RUNNING;
                }
            }

            if(!started && currentState == GDMPState.RUNNING){
                currentState = GDMPState.STOPPING;
                ticksActive = 0;
            }

            if(ticksActive > 200 && currentState == GDMPState.STOPPING){
                currentState = GDMPState.READY_TO_START;
            }

            if(currentState == GDMPState.RUNNING) tickStarted(level);
            if(currentState == GDMPState.STOPPING) tickStopped(level);

            if(modulatorInstalled){
                effect.handleModulated(level, getPowerLevel(level));
            } else {
                effect.wiggleWorldBorder(level, getPowerLevel(level) * 10);
            }
            return;
        }

        if(currentProggres > currentState.getLengths()){
            currentProggres = 0;
            currentState.getOnFinished().accept(level);

            currentState = currentState.getNext(level);
        }

        currentProggres += 1/20d * speedFactor;
        double stateProgress = currentProggres / currentState.getLengths();

        if((stateProgress * 10) < 1) return;

        messageToPersonal = Component.literal(currentState.getTitle() + ": ");
        String mid = "#".repeat((int) (stateProgress * 10));

        Component progress = Component.literal("[").withStyle(ChatFormatting.DARK_GRAY).append(Component.literal(mid).append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY)));
        messageToPersonal.append(progress);

    }

    private void tickStarted(ServerLevel serverLevel){
        int powerLevel = getPowerLevel(serverLevel);
        List<ServerPlayer> personal = getPersonal(serverLevel);

        if(wear >= 100){
            wear = 100;
            currentState = GDMPState.STOPPING;
            return;
        }

        if(personal.size() < 3){
            currentState = GDMPState.STOPPING;
            return;
        }

        if(powerLevel > 5){
            serverLevel.setWeatherParameters(0, 100, true, true);
        }

        for(ServerPlayer serverPlayer : personal){
            if(powerLevel < 1) continue;
            if(ticksActive % (20 * 15 / powerLevel) != 0) continue;

            if(!EntityHelper.hasRoofAbove(serverPlayer, 50)){
                LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(serverLevel);
                if (lightning != null) {
                    lightning.moveTo(serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ());
                    serverLevel.addFreshEntity(lightning);
                }
            }
        }

        if(hasGDMPFuel(serverLevel)){
            if(ticksActive % 300 == 0){
                if(consumeFuel(serverLevel, powerLevel)){
                    currentState = GDMPState.STOPPING;
                }
                fuelConsumption = (double) powerLevel / 12d;
            }
        } else {
            if(ticksActive % 100 == 0){
                if(consumeFuel(serverLevel, powerLevel)){
                    currentState = GDMPState.STOPPING;
                }
                fuelConsumption = (double) powerLevel / 4d;
            }
        }

        for(ServerPlayer serverPlayer : personal){
            ParticleHelper.drawMovingLineBetweenPoints(center.getCenter(),
                    serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 2, 0)
                    , 2 * powerLevel, serverLevel, ParticleTypes.END_ROD);

            ParticleHelper.spawnRotatingParticlesInCircle(2, 0.1, 15*powerLevel, serverLevel,
                    serverPlayer.position().add(0, serverPlayer.getEyeHeight() / 2, 0), ParticleTypes.END_ROD);
        }

        generatedField = Math.pow(1.5, powerLevel);
        wear += 0.001 * powerLevel;
    }

    private void tickStopped(ServerLevel serverLevel){
        serverLevel.resetWeatherCycle();

        if(!modulatorInstalled){
            effect.resetSize(serverLevel);
        }

        generatedField = 0;
        wear += 0.01;
        fuelConsumption = 0;
    }

    private boolean consumeFuel(ServerLevel serverLevel, int powerLevel){
        IItemHandler handler = serverLevel.getCapability(Capabilities.ItemHandler.BLOCK, barrel, null);
        if (handler == null) {
            return true;
        }

        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stackInSlot = handler.getStackInSlot(slot);

            if (!stackInSlot.isEmpty() && ItemHelper.isChargedRedstone(stackInSlot, serverLevel)) {
                if(ItemHelper.isChargedRedstone(stackInSlot, serverLevel)){
                    ItemStack extracted = handler.extractItem(slot, Math.round((float) powerLevel / 4), false);

                    if (!extracted.isEmpty()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private boolean hasFuel(ServerLevel serverLevel){
        IItemHandler handler = serverLevel.getCapability(Capabilities.ItemHandler.BLOCK, barrel, null);
        if (handler == null) {
            return false;
        }

        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty() && stack.is(Items.REDSTONE)) {
                if(ItemHelper.isChargedRedstone(stack, serverLevel)) return true;
            }
        }

        return false;
    }

    private boolean hasGDMPFuel(ServerLevel serverLevel){
        IItemHandler handler = serverLevel.getCapability(Capabilities.ItemHandler.BLOCK, barrel, null);
        if (handler == null) {
            return false;
        }

        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                if(ItemHelper.isGDMPFuelCell(stack, serverLevel)) return true;
            }
        }

        return false;
    }

    private void updatePlayers(ServerLevel level) {
        List<ServerPlayer> validPlayers = getPersonal(level);
        speedFactor = validPlayers.size() / (double) PLAYERS_REQUIRED * 2;

        this.bossEvent.setPlayers(validPlayers);

        float progress = Mth.clamp((float) validPlayers.size() / PLAYERS_REQUIRED, 0.0F, 1.0F);
        this.bossEvent.setProgress(progress);
        this.bossEvent.setName(Component.literal("Г.Д.М.П. Персонал: " + validPlayers.size() + "/" + PLAYERS_REQUIRED));

        updatePersonalEfficiency((int) (((double) validPlayers.size() / (double) PLAYERS_REQUIRED) * 100));
        updateMagnetField((int) generatedField);
        updateFuelConsumption((int) fuelConsumption);
        updateWear((int) wear);
        updateWorldBorderEfficiency((int) level.getWorldBorder().getSize());

        if (this.scoreboard != null && this.team != null) {
            Set<String> validNames = new HashSet<>();
            for (ServerPlayer player : validPlayers) {
                validNames.add(player.getScoreboardName());
            }

            for (String memberName : new ArrayList<>(this.team.getPlayers())) {
                if (!validNames.contains(memberName)) {
                    this.scoreboard.removePlayerFromTeam(memberName, this.team);
                }
            }

            for (ServerPlayer player : validPlayers) {
                String playerName = player.getScoreboardName();
                if (!this.team.getPlayers().contains(playerName)) {
                    this.scoreboard.addPlayerToTeam(playerName, this.team);
                    this.scoreboard.resetSinglePlayerScore(player, this.objective);
                }
            }
        }
    }

    public void stop(ServerLevel serverLevel) {
        this.bossEvent.setVisible(false);
        this.bossEvent.removeAllPlayers();

        if (this.scoreboard != null) {
            this.scoreboard.setDisplayObjective(DisplaySlot.SIDEBAR, null);

            if (this.team != null) {
                for (ServerPlayer serverPlayer : serverLevel.players()) {
                    if (this.scoreboard.getPlayersTeam(serverPlayer.getScoreboardName()) == this.team) {
                        this.scoreboard.removePlayerFromTeam(serverPlayer.getScoreboardName(), this.team);
                    }
                }
            }
        }
    }

    private boolean started(ServerLevel serverLevel){
        return serverLevel.hasNeighborSignal(lever);
    }

    private int getPowerLevel(ServerLevel serverLevel){
        return serverLevel.getBestNeighborSignal(analogLever.below());
    }

    private DisplaySlot getDisplaySlot(){
        DisplaySlot slot = DisplaySlot.teamColorToSlot(ChatFormatting.AQUA);
        if (slot != null) {
            this.scoreboard.setDisplayObjective(slot, this.objective);
        }
        return slot;
    }

    public List<ServerPlayer> getPersonal(ServerLevel level){
        Vec3 centerVec = Vec3.atCenterOf(this.center);
        double radiusSqr = (double) RADIUS * RADIUS;

        return level.getPlayers(player ->
                player.isAlive() && !player.isSpectator() && player.distanceToSqr(centerVec) <= radiusSqr
        );
    }

    public void updateMagnetField(int newValue){
        if(this.scoreboard == null) return;
        ScoreHolder line = ScoreHolder.forNameOnly("Генерируемое поле, Теслы:");
        this.scoreboard.getOrCreatePlayerScore(line, this.objective).set(newValue);
    }

    public void updateWear(int newValue){
        if(this.scoreboard == null) return;
        ScoreHolder line = ScoreHolder.forNameOnly("Износ, %:");
        this.scoreboard.getOrCreatePlayerScore(line, this.objective).set(newValue);
    }

    public void updateFuelConsumption(int newValue){
        if(this.scoreboard == null) return;
        ScoreHolder line = ScoreHolder.forNameOnly("Потребление, предмет/с:");
        this.scoreboard.getOrCreatePlayerScore(line, this.objective).set(newValue);
    }

    public void updatePersonalEfficiency(int newValue){
        if(this.scoreboard == null) return;
        ScoreHolder line = ScoreHolder.forNameOnly("Эффективность персонала, %:");
        this.scoreboard.getOrCreatePlayerScore(line, this.objective).set(newValue);
    }

    public void updateWorldBorderEfficiency(int newValue){
        if(this.scoreboard == null) return;
        ScoreHolder line = ScoreHolder.forNameOnly("Радиус границы мира, Б:");
        this.scoreboard.getOrCreatePlayerScore(line, this.objective).set(newValue);
    }
}
