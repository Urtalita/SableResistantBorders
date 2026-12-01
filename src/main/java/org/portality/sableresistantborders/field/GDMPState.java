package org.portality.sableresistantborders.field;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import org.portality.sableresistantborders.SRBData;
import org.portality.sableresistantborders.Sableresistantborders;
import org.portality.sableresistantborders.utill.ItemHelper;

import java.util.function.Consumer;

import static org.portality.sableresistantborders.systems.Breakthrough.sendToAll;

public enum GDMPState {
    SETUP_CALCULATING("Расчёт нужных мощностей магнитов", true, 120, GDMPState::onCaclulatingFinished),
    SETUP_REACTOR("Настройка реактора", true, 150, GDMPState::onReactorFinished),
    SETUP_CHECKING("Проверка систем Г.Д.М.П", true, 200, GDMPState::onCheckingFinished),
    SETUP_PROTOCOL("Составление протоколов", true, 200, GDMPState::onProtocolFinished),

    INVENTOR_INSTALLING("Установка инвентора", true, 240, GDMPState::onInventorInstalled),

    READY_TO_START("Готовность к запуску", false, 10000, null),
    RUNNING("Запущен", false, 10000, null),
    STOPPING("Выключение", false, 10000, null),

    WAIT_FOR_RESOURCES("Ожидание ресурсов", false, 10000, null),
    ;

    private final String title;
    private final boolean setup;
    private final int lengths;
    private final Consumer<ServerLevel> onFinished;

    private static final GDMPState[] VALS = values();

    GDMPState(String title, boolean setup, int lengths, Consumer<ServerLevel> onFinished) {
        this.title = title;
        this.setup = setup;
        this.lengths = lengths;
        this.onFinished = onFinished;
    }

    public GDMPState getNext(ServerLevel serverLevel){
        if(this == GDMPState.WAIT_FOR_RESOURCES) return GDMPState.INVENTOR_INSTALLING;
        if(this == GDMPState.STOPPING) return GDMPState.READY_TO_START;
        SRBData.get(serverLevel).setDirty();
        return VALS[(this.ordinal() + 1) % VALS.length];
    }

    private static final String protocolSNBT = """
            {components:{"create:clipboard_content":{pages:[[{checked:0b,icon:{},item_amount:0,text:"   ТЕХНИКА БЕЗОПАСТНОСТИ"},{checked:0b,icon:{},item_amount:0,text:"1) любые предметы содержащие медь или железо не должны находится в инвенторях игроков в зоне эффективного радиуса"},{checked:0b,icon:{},item_amount:0,text:"не следование данному правилу может вести к мгновенной смерти из за разрыва или перегрева"},{checked:0b,icon:{},item_amount:0,text:"2)включение Г.Д.М.П не должно быть резким добавляйте мощность медленно и последовательно"}],[{checked:0b,icon:{},item_amount:0,text:"3)в зоне эффективного радиуса персоналу всегда нужен блок-диэлектрик над головой так как по некоторым расчётам Г.Д.М.П способен на ионизацию воздуха в эффективном радиусе "},{checked:0b,icon:{},item_amount:0,text:"4)не допускайте контакта любого оборудования с водой"},{checked:0b,icon:{},item_amount:0,text:"5)убедитесь в наличии изолированных аварийных выходов перед запуском"}],[{checked:0b,icon:{},item_amount:0,text:"       Протокол запуска"},{checked:0b,icon:{},item_amount:0,text:"Эффективный радиус - знона в размере 100 +- 20 блоков от центра Г.Д.М.П в котором поле имеет наибольший эффект на окружающую среду"},{checked:0b,icon:{},item_amount:0,text:"1) перед запуском проверьте исполнение всех пунктов техники безопастности"},{checked:0b,icon:{},item_amount:0,text:"2)постоянно следите за потреблением износом и вырабатываемым полем"}],[{checked:0b,icon:{},item_amount:0,text:'3)загрузите нужное топливо в топливный ижектор "Б.О.Ч.К.А."'},{checked:0b,icon:{},item_amount:0,text:"4)подайте напряжение на ядро используя главный рычаг уравления"},{checked:0b,icon:{},item_amount:0,text:"5)медленно и осторожно отрегулируйте мощность используя дополнительный рычаг управления"},{checked:0b,icon:{},item_amount:0,text:"6) не покидайте объект до выключения"}],[{checked:0b,icon:{},item_amount:0,text:"Протокол аварийного выключения"},{checked:0b,icon:{},item_amount:0,text:"следуйте этим шагам если можете в случае любой аварии на Объекте"},{checked:0b,icon:{},item_amount:0,text:"1)резко отключите все системы"},{checked:0b,icon:{},item_amount:0,text:'2)уберите всё топливо из топливного инжектора "Б.О.Ч.К.А."'},{checked:0b,icon:{},item_amount:0,text:"3)эвакуируйтесь с обекта соблюдая ТБ"},{checked:0b,icon:{},item_amount:0,text:"4)молитесь"}]],previously_opened_page:1,read_only:0b,type:"written"},"minecraft:custom_name":'"Протоколы"'},count:1,id:"create:clipboard"}
            """;

    private static ItemStack cachedProtocol = null;


    private static ItemStack createProtocol(ServerLevel serverLevel) {
        if (cachedProtocol == null) {
            try {
                CompoundTag tag = TagParser.parseTag(protocolSNBT);
                cachedProtocol = ItemStack.parseOptional(serverLevel.registryAccess(), tag);
                ItemHelper.forceEnchant(cachedProtocol, serverLevel, Enchantments.PROTECTION, 5);

            } catch (CommandSyntaxException e) {
                throw new RuntimeException("Ошибка выдачи протокола", e);
            }
        }
        return cachedProtocol.copy();
    }

    private static void onCaclulatingFinished(ServerLevel serverLevel){
        sendToAll(serverLevel, "Результаты предварительных вычислений", true);
        sendToAll(serverLevel, "Г.Д.М.П обладет _не виданной раньше мощностью_", false);
        sendToAll(serverLevel, "Поэтому мы _не можем точно_ предсказать последствия", false);
        sendToAll(serverLevel, "экспериментов с _использованием этой установки_", false);
        sendToAll(serverLevel, "Так как на таких энергиях _наши теории ломаются_", false);

        sendToAll(serverLevel, "---------------------------", false);

        sendToAll(serverLevel, "Мы будем использовать очень оптимистичную", false);
        sendToAll(serverLevel, "Оценку максимальной мощности и надеяться, что", false);
        sendToAll(serverLevel, "реальная мощность не превысит её", false);
    }

    private static void onReactorFinished(ServerLevel serverLevel){
        sendToAll(serverLevel, "Результаты настройки реактора", true);
        sendToAll(serverLevel, "Г.Д.М.П имеет встроенный реактор на редстоуне", false);
        sendToAll(serverLevel, "Однако для достижения _полной мощности_ и _для запуска_", false);
        sendToAll(serverLevel, "Могут потребоваться _тонны редстоуна_", false);
        sendToAll(serverLevel, "Если мы найдём топливо с", false);
        sendToAll(serverLevel, "_большей энергитической ёмкостью_, проблема", false);
        sendToAll(serverLevel, "будет решенна...", false);
        sendToAll(serverLevel, "...вроде RFI занимались разработками в этой сфере", false);
    }

    private static void onCheckingFinished(ServerLevel serverLevel){
        sendToAll(serverLevel, "Результаты проверки систем", true);
        sendToAll(serverLevel, "Все системы _включая ядро_ в норме", false);
        sendToAll(serverLevel, "И функционируют _как ожидалось_", false);
    }

    private static void onProtocolFinished(ServerLevel serverLevel){
        sendToAll(serverLevel, "Результаты составления протоколов", true);
        sendToAll(serverLevel, "Была соствленна _техника безопасности_,", false);
        sendToAll(serverLevel, "Протокол _аварийного выключения_,", false);
        sendToAll(serverLevel, "Протокол _запуска Г.Д.М.П_", false);

        for(ServerPlayer serverPlayer : Sableresistantborders.gdmp.getPersonal(serverLevel)){
            if (!serverPlayer.getInventory().add(createProtocol(serverLevel))) {
                serverPlayer.drop(createProtocol(serverLevel), false);
            }
        }
    }

    private static void onInventorInstalled(ServerLevel serverLevel){
        sendToAll(serverLevel, "Инвентор _установеленн_, настроен и проверен", true);
        sendToAll(serverLevel, "Г Д М П готов к _тестовому запуску_ с переменным полем", true);
        sendToAll(serverLevel, "Следите за _состоянием_ барьера", true);
        Sableresistantborders.gdmp.modulatorInstalled = true;
    }

    public int getLengths() {
        return lengths;
    }

    public String getTitle() {
        return title;
    }

    public boolean isSetup() {
        return setup;
    }

    public Consumer<ServerLevel> getOnFinished() {
        return onFinished;
    }
}
