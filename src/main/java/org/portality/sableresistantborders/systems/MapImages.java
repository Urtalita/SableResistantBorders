package org.portality.sableresistantborders.systems;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.portality.sableresistantborders.Sableresistantborders;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Optional;

public enum MapImages {
    BACKTANK("bg2", 2, 2, "Схема бака с воздухом"),
    YLKP("ylkp", 2, 3, "схема У-ЛКП"),
    LANTERN("lantern", 2, 3, "схема ФОНАРЬ [тестовая версия]"),
    CHARGED_REDSTONE("redstone", 2, 2, "заряженный редстоун [ТЕОРИЯ]"),
    ;

    public String getImageName() {
        return image;
    }

    private final String image;
    private final int x;
    private final int y;
    private final String desc;

    MapImages(String image, int y, int x, String desc) {
        this.image = image;
        this.x = x;
        this.y = y;
        this.desc = desc;
    }

    public void giveCustomMap(ServerPlayer serverPlayer){
        giveCustomMap(serverPlayer, this);
    }

    public static void giveCustomMap(ServerPlayer serverPlayer, MapImages image){
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(Sableresistantborders.MODID, image.image + ".png");

        if(serverPlayer.getServer() == null) return;
        Optional<Resource> resource = serverPlayer.getServer().getResourceManager().getResource(location);

        if (resource.isPresent()) {
            try (InputStream stream = resource.get().open()) {
                giveSplitMap(serverPlayer, stream, image.y, image.x, image.desc);
            } catch (Exception ignored) {}
        }
    }

    public static void giveSplitMap(ServerPlayer player, InputStream imageStream, int cols, int rows, String desc) throws Exception {
        ServerLevel level = player.serverLevel();
        BufferedImage original = ImageIO.read(imageStream);

        int totalWidth = cols * 128;
        int totalHeight = rows * 128;

        BufferedImage fullScaled = new BufferedImage(totalWidth, totalHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = fullScaled.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(original, 0, 0, totalWidth, totalHeight, null);
        g.dispose();

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                BufferedImage tile = fullScaled.getSubimage(col * 128, row * 128, 128, 128);

                MapItemSavedData mapData = MapItemSavedData.createFresh(
                        0, 0, (byte) 0, false, false, level.dimension()
                ).locked();

                for (int y = 0; y < 128; y++) {
                    for (int x = 0; x < 128; x++) {
                        mapData.colors[x + y * 128] = findNearestMapColor(tile.getRGB(x, y));
                    }
                }
                mapData.setDirty();

                MapId mapId = level.getFreeMapId();
                level.setMapData(mapId, mapData);

                ItemStack mapStack = new ItemStack(Items.FILLED_MAP);
                mapStack.set(DataComponents.MAP_ID, mapId);
                String toFormat = desc + " [%d, %d]";

                mapStack.set(DataComponents.CUSTOM_NAME, Component.literal(
                        String.format(toFormat, col + 1, row + 1)
                ));

                if (!player.getInventory().add(mapStack)) {
                    player.drop(mapStack, false);
                }
            }
        }
    }

    private static byte findNearestMapColor(int argb) {
        int alpha = (argb >> 24) & 0xFF;
        if (alpha < 128) return 0;

        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;

        byte bestId = 0;
        double minDistance = Double.MAX_VALUE;

        for (int colorId = 1; colorId < 62; colorId++) {
            MapColor mc = MapColor.byId(colorId);
            if (mc == MapColor.NONE) continue;

            for (MapColor.Brightness brightness : MapColor.Brightness.values()) {

                int packed = mc.calculateRGBColor(brightness);
                int mr = packed & 0xFF;
                int mg = (packed >> 8) & 0xFF;
                int mb = (packed >> 16) & 0xFF;

                double dist = Math.pow(r - mr, 2) + Math.pow(g - mg, 2) + Math.pow(b - mb, 2);
                if (dist < minDistance) {
                    minDistance = dist;
                    bestId = mc.getPackedId(brightness);
                }
            }
        }
        return bestId;
    }
}
