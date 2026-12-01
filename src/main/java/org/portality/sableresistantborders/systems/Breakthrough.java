package org.portality.sableresistantborders.systems;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import org.portality.sableresistantborders.Sableresistantborders;
import org.portality.sableresistantborders.field.GDMPState;
import org.portality.sableresistantborders.utill.ItemHelper;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.Consumer;

public enum Breakthrough {
    SKY(Breakthrough::skyBreakthrough, "skyblue", false),
    YLKP(Breakthrough::yLKPBreakthrough, "ylkp", true),
    BARRIER(Breakthrough::barrier, "barrier", true),
    BACKTANK(Breakthrough::backtank, "backtank", true),

    MODERNISED_BACKTANK(Breakthrough::modernisedBacktank, "modernised_backtank", true),
    CHARGED_REDSTONE(Breakthrough::chargedRedstoneBreakthrough, "charged_redstone", true),
    PROPERTIES(Breakthrough::elementProperties, "properties", true),
    YLKP2(Breakthrough::ylkpNotWork, "ylkp2", true),

    GDMP_FUEL(Breakthrough::GDMPfuel, "gdmp_fuel", true),
    GDMP_MODULATION(Breakthrough::GDMPsignalModulating, "gdmp_modulation", true),

    LANTERN(Breakthrough::lantern, "lantern", false),
    ;

    private final Consumer<ServerPlayer> breakthrough;
    private final String name;

    private boolean granted;
    Breakthrough(Consumer<ServerPlayer> breakthrough, String name, boolean granted) {
        this.breakthrough = breakthrough;
        this.name = name;
        this.granted = granted;
    }

    public void execute(ServerPlayer serverPlayer, String diffName){
        for(ServerPlayer diffPlayer : serverPlayer.serverLevel().players()){
            if(!diffName.equals(diffPlayer.getName().getString())){continue;}

            execute(diffPlayer);
        }
    }

    public void execute(ServerPlayer serverPlayer){
        if(this.granted) return;

        MutableComponent name = Component.literal("<" + serverPlayer.getName().getString() + ">").withStyle(ChatFormatting.GRAY);
        Component second = Component.keybind(" - совершил открытие: ").withStyle(ChatFormatting.DARK_GRAY);
        MutableComponent mutableComponent = name.append(second);

        for(ServerPlayer player : serverPlayer.serverLevel().players()){
            player.sendSystemMessage(mutableComponent);
        }

        this.granted = true;
        this.breakthrough.accept(serverPlayer);
    }

    private static void backtank(ServerPlayer serverPlayer){
        sendToAll(serverPlayer.serverLevel(),"_Улучшенный бак с воздухом_ - конструкция была", false);
        sendToAll(serverPlayer.serverLevel(),"измененна и теперь бак _эффективнее_ расходует воздух", false);
        sendToAll(serverPlayer.serverLevel(),"при контакте с _внешним_ и _локальным_ полем", false);
        sendToAll(serverPlayer.serverLevel(),"для крафта соедините обычный бак, и механизм точности", false);

        MapImages.BACKTANK.giveCustomMap(serverPlayer);
    }

    private static void barrier(ServerPlayer serverPlayer){
        sendToAll(serverPlayer.serverLevel(),"_Барьер_, ослабевает со временем", false);
    }

    private static void skyBreakthrough(ServerPlayer serverPlayer){
        sendToAll(serverPlayer.serverLevel(),"_Небо оказывается то голубое_, я не знал такого", false);
    }

    private static void yLKPBreakthrough(ServerPlayer serverPlayer){
        sendToAll(serverPlayer.serverLevel(),"_У-ЛКП_ - Улучшенный _локальный_ подавитель поля", false);
        sendToAll(serverPlayer.serverLevel(),"Используя свойства _искажённого обсидиана_", false);
        sendToAll(serverPlayer.serverLevel(),"Это устройство _должно быть_ способно подавить поле _искажённого игрока_", false);
        sendToAll(serverPlayer.serverLevel(),"Было разработанно _Шифтом_ в результате _длительных исследований_", false);

        MapImages.giveCustomMap(serverPlayer, MapImages.YLKP);
    }

    private static void chargedRedstoneBreakthrough(ServerPlayer serverPlayer){
        sendToAll(serverPlayer.serverLevel(),"_Заряженный редстоун_ - _теоритический_ предмет, ", false);
        sendToAll(serverPlayer.serverLevel(),"_должен быть_ способен хранить _какое то_ количество энергии", false);
        sendToAll(serverPlayer.serverLevel(),"а также иметь _эффект_ на поле", false);
        sendToAll(serverPlayer.serverLevel(),"крафт изображён на схеме", false);
        sendToAll(serverPlayer.serverLevel()," ", false);
        sendToAll(serverPlayer.serverLevel(),"Цепочка открытий _1/?_", false);

        MapImages.giveCustomMap(serverPlayer, MapImages.CHARGED_REDSTONE);
    }

    private static void modernisedBacktank(ServerPlayer serverPlayer){
        sendToAll(serverPlayer.serverLevel(),"Модернизированный бак с воздухом_ - конструкция была", false);
        sendToAll(serverPlayer.serverLevel(),"усовершенствованна и теперь бак _ещё немного эффективнее_ расходует воздух", false);
        sendToAll(serverPlayer.serverLevel(),"а также модернезированный бак теперь обладает _повышенной_ защитой и прочностью", false);
        sendToAll(serverPlayer.serverLevel(),"для крафта соедините _улучшенный бак_, блок меди, редстоун, лист латуни", false);
        sendToAll(serverPlayer.serverLevel()," ", false);
        sendToAll(serverPlayer.serverLevel(),"Цепочка открытий _2/?_", false);

        MapImages.BACKTANK.giveCustomMap(serverPlayer);
    }

    private static void elementProperties(ServerPlayer serverPlayer){
        sendToAll(serverPlayer.serverLevel(),"Похоже что _редстоун_ и _лазурит_ имеют _противоположенный_ эффект на поле", false);
        sendToAll(serverPlayer.serverLevel(),"Тем не менее они как то _связанны_ между собой", false);
        sendToAll(serverPlayer.serverLevel()," ", false);
        sendToAll(serverPlayer.serverLevel(),"Цепочка открытий _3/?_", false);
    }

    private static void ylkpNotWork(ServerPlayer serverPlayer){
        sendToAll(serverPlayer.serverLevel(),"Похоже что УЛКП не работает _как ожидалось_ независимо от мощности", false);
        sendToAll(serverPlayer.serverLevel(),"Возможно нужно нечно имеющее _абсолютно другой принцип_ работы", false);
        sendToAll(serverPlayer.serverLevel(),"Имеем ли мы на руках _достаточно информации_ чтобы построить такой механизм?", false);
        sendToAll(serverPlayer.serverLevel()," ", false);
        sendToAll(serverPlayer.serverLevel(),"Цепочка открытий _4/?_", false);
    }

    private static void GDMPfuel(ServerPlayer serverPlayer){
        sendToAll(serverPlayer.serverLevel(),"Редстоун-реактор Г Д Л П использует _заряженный редстоун_ неэффективно", false);
        sendToAll(serverPlayer.serverLevel(),"эту эффективность можно повысить немного адаптировав топливо", false);
        sendToAll(serverPlayer.serverLevel(),"_Топливная ячейка Г Д Л П_ - может работать до _3 раз дольше_ заряженного редстоуна", false);
        sendToAll(serverPlayer.serverLevel(),"крафтится из заряженного редстоуна, пустой бутылки, _кусочка_ цинка и _кусочка_ золота", false);

        InWorldCraft.GDMP_FUEL_CELL.open();
    }

    private static void GDMPsignalModulating(ServerPlayer serverPlayer){
        sendToAll(serverPlayer.serverLevel(),"Невероятно мощное постоянное магнитное поле Г Д М П может колебать барьер", false);
        sendToAll(serverPlayer.serverLevel(),"однако это не совсем то что нам нужно, что если мы усовершенствуем конструкцию так", false);
        sendToAll(serverPlayer.serverLevel(),"чтобы она работала с переменным током c тонко настраиваемыми параметрами", false);
        sendToAll(serverPlayer.serverLevel(),"тогда, получится изменающеесе во времени магнитное поле которое _может влиять на барьер_", false);
        sendToAll(serverPlayer.serverLevel(),"_Инвертор Г Д М П_ - мощная установка преобразующая _постояный ток_ от реактора", false);
        sendToAll(serverPlayer.serverLevel(),"в _переменный_", false);

        Sableresistantborders.gdmp.currentState = GDMPState.INVENTOR_INSTALLING;
    }

    @Unique
    private static final String sableResistantBorders$protocolSNBT = """
            {components:{"create:clipboard_content":{pages:[[{checked:0b,icon:{},item_amount:0,text:"     ФОНАРЬ - инструкция"},{checked:0b,icon:{},item_amount:0,text:"Обычный режим"},{checked:0b,icon:{},item_amount:0,text:'Чтобы запустить ФОНАРЬ в обычном режиме положите обычный редстоун в топливный инжектор         "Б О Ч К А" и подайте редстоун сигнал на магнит '},{checked:0b,icon:{},item_amount:0,text:"характеристики генерируемого антиполя:"},{checked:0b,icon:{},item_amount:0,text:"напряжённость: -0.5"},{checked:0b,icon:{},item_amount:0,text:"радиус: 7 блоков"},{checked:0b,icon:{},item_amount:0,text:"потребление: 0.16 редстоун/c"}],[{checked:0b,icon:{},item_amount:0,text:"устройство в обычном режиме полностью безопасно для игроков, разве что у искажённых может иногда вызвать головокружение и усталость"},{checked:0b,icon:{},item_amount:0,text:"в обычном режиме нагрузка на реактор и магнит небольшие и поэтому скорость износа пренебрежимо мала
            "},{checked:0b,icon:{},item_amount:0,text:"антиполе затухает линейно с расстоянием"},{checked:0b,icon:{},item_amount:0,text:"--> форсированный режим"}],[{checked:0b,icon:{},item_amount:0,text:"  форсированный режим"},{checked:0b,icon:{},item_amount:0,text:"теоритически ФОНАРЬ можно разогнать при помощи заряженного редстоуна но мы пока не знаем как"}]],previously_opened_page:2,read_only:0b,type:"written"}},count:1,id:"create:clipboard"}
            """;

    @Unique
    private static ItemStack sableResistantBorders$cachedProtocol = null;

    @Unique
    private static ItemStack sableResistantBorders$createProtocol(ServerLevel serverLevel) {
        if (sableResistantBorders$cachedProtocol == null) {
            try {
                CompoundTag tag = TagParser.parseTag(sableResistantBorders$protocolSNBT);
                sableResistantBorders$cachedProtocol = ItemStack.parseOptional(serverLevel.registryAccess(), tag);
                ItemHelper.forceEnchant(sableResistantBorders$cachedProtocol, serverLevel, Enchantments.PROTECTION, 3);

            } catch (CommandSyntaxException e) {
                throw new RuntimeException("Ошибка выдачи протокола", e);
            }
        }
        return sableResistantBorders$cachedProtocol.copy();
    }

    private static void lantern(ServerPlayer serverPlayer) {
        sendToAll(serverPlayer.serverLevel(),"Пока нет доступа к _сверхмощным_ установкам, стоит _продолжать разрабатывать_", false);
        sendToAll(serverPlayer.serverLevel(),"устройства _малой_ мощности, _ФОНАРЬ_ - устройство _в теории_ способное отталкивать", false);
        sendToAll(serverPlayer.serverLevel(),"поле, _подобно Г Д М П_ но на _малых_ радиусах, изначально разрабатывалось как _конкурент_ ", false);
        sendToAll(serverPlayer.serverLevel(),"УЛКП, имеет _редстоун-реактор_ малой мощности способный работать как и на обычном, так", false);
        sendToAll(serverPlayer.serverLevel(),"и на _заряженном_ редстоуне", false);
        sendToAll(serverPlayer.serverLevel(),"Работает на _физических конструкциях_", false);

        if (!serverPlayer.getInventory().add(sableResistantBorders$createProtocol(serverPlayer.serverLevel()))) {
            serverPlayer.drop(sableResistantBorders$createProtocol(serverPlayer.serverLevel()), false);
        }

        MapImages.LANTERN.giveCustomMap(serverPlayer);
    }


    public static void sendToAll(ServerLevel serverLevel, String string, boolean header){
        for(ServerPlayer serverPlayer : serverLevel.players()){
            serverPlayer.sendSystemMessage(format(string, header));
        }
    }

    public static Component format(String string, boolean header){
        String[] splited = string.split("_");

        MutableComponent component = Component.literal("");
        for(int i = 0; i < splited.length; i++){
            ChatFormatting formatting = ChatFormatting.YELLOW;

            if(i % 2 == 0){
                formatting = ChatFormatting.GOLD;
            }

            if(header) formatting = ChatFormatting.DARK_GRAY;

            component.append(Component.literal(splited[i]).withStyle(formatting));
        }

        return component;
    }

    public String getName() {
        return name;
    }
}
