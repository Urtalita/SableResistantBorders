package org.portality.sableresistantborders;

import com.mojang.logging.LogUtils;
import com.simibubi.create.AllItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.portality.sableresistantborders.field.EnderRedstoneField;
import org.portality.sableresistantborders.field.GDMP;
import org.portality.sableresistantborders.systems.Breakthrough;
import org.portality.sableresistantborders.systems.ResCommand;
import org.portality.sableresistantborders.utill.ComponentHelper;
import org.portality.sableresistantborders.systems.MapImages;
import org.portality.sableresistantborders.utill.EntityHelper;
import org.slf4j.Logger;

import java.util.*;

import static org.portality.sableresistantborders.utill.EntityHelper.isDistorted;
import static org.portality.sableresistantborders.utill.EntityHelper.isImmune;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(Sableresistantborders.MODID)
public class Sableresistantborders {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "sableresistantborders";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static EnderRedstoneField field = new EnderRedstoneField(4, 1.1);
    public static GDMP gdmp = new GDMP(new BlockPos(424, 123, 110), new BlockPos(394, 74, 108), new BlockPos(394, 74, 112), new BlockPos(393, 74, 110));
    //public static GDMP gdmp = new GDMP(new BlockPos(0, 100, 0), new BlockPos(0, 100, 0), new BlockPos(0, 100, 0), new BlockPos(0, 100, 0));

    public static HashMap<UUID, String> distortedPlayers = new HashMap<>();
    public static HashMap<UUID, String> immunePlayers = new HashMap<>();

    public static final String[] dohodyagi = {
            "marshall31_",
            "TOMAT___",
            "MrCommandB",
            "edddd",
            "Lexx987654321",
            "BopnelMeHeN",
            "Se9000",
            "Dev"
    };

    public static final String[] immuneNames = {
            "Creator_1904",
            "Player2"
    };

    public Sableresistantborders(IEventBus modEventBus, ModContainer modContainer) {
        NeoForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer serverPlayer)) {return;}

        if(Arrays.stream(dohodyagi).toList().contains(player.getName().getString())){
            distortedPlayers.put(serverPlayer.getUUID(), player.getName().getString());
            field.addPointSource(serverPlayer.getUUID(), player.position(), 0.3);
        }

        if(Arrays.stream(immuneNames).toList().contains(player.getName().getString())){
            immunePlayers.put(serverPlayer.getUUID(), player.getName().getString());
            field.addPointSource(serverPlayer.getUUID(), player.position(), -0.2);
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            UUID uuid = player.getUUID();

            if(isDistorted(uuid)){
                distortedPlayers.remove(uuid);
                field.removePointSource(uuid);
            }

            if(isImmune(uuid)){
                immunePlayers.remove(uuid);
                field.removePointSource(uuid);
            }
        }
    }

    @SubscribeEvent
    public void onServerTick(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        if (serverLevel.dimension() != Level.OVERWORLD) return;
        field.tick(serverLevel);
        gdmp.tick(serverLevel);
    }

    @SubscribeEvent
    public void onServerChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String rawMessage = event.getRawText();
        Component messageComponent = event.getMessage();

        RandomSource source = event.getPlayer().level().random;
        String name = player.getName().getString();
        event.setMessage(messageComponent);

        boolean containsSga = ComponentHelper.containsSga(rawMessage);
        boolean distorted = EntityHelper.isDistorted(player);
        boolean ignorePlayer = false;

        if(rawMessage.startsWith("=giveimage/")){
            String[] command = rawMessage.split("/");
            if(command.length != 2) return;
            String mapName = command[1];

            for(MapImages value : MapImages.values()){
                if(value.getImageName().equals(mapName)) value.giveCustomMap(player);
            }

            event.setCanceled(true);
        }

        if(rawMessage.startsWith("=breakthrough/")){
            String[] command = rawMessage.split("/");
            if(command.length != 3) return;
            String breakthrough = command[2];
            String diffName = command[1];

            for(Breakthrough value : Breakthrough.values()){
                if(breakthrough.equals(value.getName())){
                    value.execute(player, diffName);
                }
            }

            event.setCanceled(true);
        }

        if(rawMessage.startsWith("?=sableresistantborders/")){
            ResCommand.tryRun(player, rawMessage);
            event.setCanceled(true);
        }

        if(rawMessage.startsWith("sga=") && distorted){
            String updatedMessage = ComponentHelper.translateToSga(rawMessage);

            if(!rawMessage.equals(updatedMessage)){
                rawMessage = updatedMessage.substring(4);
                event.setMessage(Component.literal(updatedMessage));
                containsSga = true;
                ignorePlayer = true;
            }
        }

        if(rawMessage.startsWith("format=")){
            if(rawMessage.length() < 8) return;
            event.setCanceled(true);

            MutableComponent component = Component.literal("<").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(name).withStyle(ChatFormatting.WHITE)
                            .append(Component.literal("> ").withStyle(ChatFormatting.GRAY)));

            MutableComponent message = component.append(Breakthrough.format(rawMessage.substring(7), false));
            for(ServerPlayer serverPlayer : player.serverLevel().players()){
                serverPlayer.sendSystemMessage(message);
            }
        }

        if(distorted)
            event.setMessage(ComponentHelper.replaceSgaWithChance(rawMessage, 0.05, source));

        if(!containsSga) return;

        for(ServerPlayer serverPlayer : player.serverLevel().players()){
            if(isDistorted(serverPlayer)){
                String string = ComponentHelper.translateSga(rawMessage);
                Component component = Component.literal("<" + name + "> ").withStyle(ChatFormatting.DARK_GRAY).append(Component.literal(string).withStyle(ChatFormatting.GRAY));

                serverPlayer.sendSystemMessage(component);
            }
        }
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof ThrownEnderpearl pearl) {
            if(pearl.level() instanceof ServerLevel serverLevel){
                if(field.getDistanceToWorldBorder(serverLevel, pearl.getX(), pearl.getZ()) < 50){
                    Vec3 direction = field.getWbDirection(serverLevel, pearl.getX(), pearl.getZ());
                    pearl.addDeltaMovement(direction.scale(0.1f));
                }
            }
        }
    }

    @SubscribeEvent
    public void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        ItemStack craftedStack = event.getCrafting();
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        if (craftedStack.is(AllItems.COPPER_BACKTANK) || craftedStack.is(AllItems.NETHERITE_BACKTANK)) {
            Breakthrough.BACKTANK.execute(serverPlayer);
        }
    }

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            if(event.getChunk().getPos().equals(gdmp.getChunkPos())){
                gdmp.load(serverLevel);
            }
        }
    }

    @SubscribeEvent
    public void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            if(event.getChunk().getPos().equals(gdmp.getChunkPos())){
                gdmp.stop(serverLevel);
            }
        }
    }

    /*
    @SubscribeEvent
    public void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            SRBData.get(serverLevel);
        }
    }

     */
}
