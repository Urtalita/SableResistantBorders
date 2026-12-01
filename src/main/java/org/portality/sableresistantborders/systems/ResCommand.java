package org.portality.sableresistantborders.systems;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;
import org.portality.sableresistantborders.Sableresistantborders;
import org.portality.sableresistantborders.utill.ComponentHelper;
import org.portality.sableresistantborders.utill.EntityHelper;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public enum ResCommand {
    DOHODYAGI_LIST("?=sableresistantborders/dohodyagi", ResCommand::getList),
    MAKE_DOHODYAGOY("?=sableresistantborders/dohodyagoy", ResCommand::makeDohodiagoy),
    CURE("?=sableresistantborders/cure", ResCommand::cure),
    MAKE_IMMUNE("?=sableresistantborders/immune", ResCommand::makeImmune),
    CHANGE_FIELD("?=sableresistantborders/changefield", ResCommand::changeField),
    PRINT_CRAFT("?=sableresistantborders/print_crafts", ResCommand::printAllCrafts),
    SNBT("?=sableresistantborders/snbt", ResCommand::snbt)
    ;

    private final String path;
    private final BiConsumer<ServerPlayer, String> command;

    ResCommand(String path, BiConsumer<ServerPlayer, String> command) {
        this.path = path;
        this.command = command;
    }

    public static void tryRun(ServerPlayer serverPlayer, String command){
        for(ResCommand executed : ResCommand.values()){
            if(executed.path.equals(command.split(" ")[0])){
                executed.command.accept(serverPlayer, command);
            }
        }
    }

    private static void getList(ServerPlayer serverPlayer, String command){
        for(String s : Sableresistantborders.dohodyagi){
            serverPlayer.sendSystemMessage(Component.literal(s));
        }
        serverPlayer.sendSystemMessage(Component.empty());
        for(String s : Sableresistantborders.distortedPlayers.values()){
            serverPlayer.sendSystemMessage(Component.literal(s));
        }
    }

    private static void makeDohodiagoy(ServerPlayer serverPlayer, String command){
        String[] splitted = command.split(" ");
        if(splitted.length != 2) return;

        String name = splitted[1];
        ServerPlayer secondPlayer = EntityHelper.getPlayerByName(serverPlayer.serverLevel(), name);
        if(secondPlayer != null) {
            Sableresistantborders.distortedPlayers.put(secondPlayer.getUUID(), name);
            Sableresistantborders.field.addPointSource(secondPlayer.getUUID(), secondPlayer.position(), 0.3);
            serverPlayer.sendSystemMessage(Component.literal("Успех"));
        }
    }

    private static void makeImmune(ServerPlayer serverPlayer, String command){
        String[] splitted = command.split(" ");
        if(splitted.length != 2) return;

        String name = splitted[1];
        ServerPlayer secondPlayer = EntityHelper.getPlayerByName(serverPlayer.serverLevel(), name);
        if(secondPlayer != null) {
            Sableresistantborders.immunePlayers.put(serverPlayer.getUUID(), name);
            Sableresistantborders.field.addPointSource(serverPlayer.getUUID(), secondPlayer.position(), -0.2);
            serverPlayer.sendSystemMessage(Component.literal("Успех"));
        }
    }

    private static void cure(ServerPlayer serverPlayer, String command) {
        String[] splitted = command.split(" ");
        if(splitted.length != 2) return;

        String name = splitted[1];
        ServerPlayer secondPlayer = EntityHelper.getPlayerByName(serverPlayer.serverLevel(), name);
        if(secondPlayer != null) {
            Sableresistantborders.distortedPlayers.remove(serverPlayer.getUUID());
            Sableresistantborders.field.removePointSource(serverPlayer.getUUID());
            serverPlayer.sendSystemMessage(Component.literal("Успех"));
        }
    }

    private static void changeField(ServerPlayer serverPlayer, String command) {
        String[] splitted = command.split(" ");
        if(splitted.length != 4) return;

        String name = splitted[1];
        String strength = splitted[2];
        String radius = splitted[3];

        if(ComponentHelper.isNumeric(strength) && ComponentHelper.isNumeric(radius)){
            double strengthD = Double.parseDouble(strength);
            double radiusD = Double.parseDouble(radius);

            ServerPlayer secondPlayer = EntityHelper.getPlayerByName(serverPlayer.serverLevel(), name);
            if(secondPlayer != null) {
                Sableresistantborders.field.removePointSource(serverPlayer.getUUID());
                Sableresistantborders.field.addPointSource(serverPlayer.getUUID(), secondPlayer.position(), strengthD, radiusD);
                serverPlayer.sendSystemMessage(Component.literal("Успех"));
            }
        }
    }

    private static void printAllCrafts(ServerPlayer serverPlayer, String command) {
        Breakthrough.sendToAll(serverPlayer.serverLevel(), "_Улучшенный бак_ - обычный бак + механизм точности", false);
        Breakthrough.sendToAll(serverPlayer.serverLevel(), "Модернезированный бак_ - улучшенный бак + блок меди + редстоун + лист латуни", false);
        Breakthrough.sendToAll(serverPlayer.serverLevel(), "_Заряженный редстоун_ - редстоун, лазурит, эндер пёрл", false);
    }

    private static void snbt(ServerPlayer serverPlayer, String string) {
        ItemStack stack = serverPlayer.getMainHandItem();
        if (!stack.isEmpty()) {
            net.minecraft.nbt.Tag tag = stack.save(serverPlayer.level().registryAccess());
            String snbt = tag.getAsString();

            Sableresistantborders.LOGGER.info("COPIED_ITEM_SNBT: {}", snbt);
            serverPlayer.sendSystemMessage(Component.literal(snbt));
        }
    }
}
