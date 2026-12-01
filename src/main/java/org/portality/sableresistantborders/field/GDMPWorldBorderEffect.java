package org.portality.sableresistantborders.field;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.BorderStatus;
import net.minecraft.world.level.border.WorldBorder;

public class GDMPWorldBorderEffect {
    private int originSize = 1850;
    private GDMPState state = GDMPState.READY_TO_START;

    public void updateState(GDMPState updated){
        this.state = updated;
    }

    public void wiggleWorldBorder(ServerLevel serverLevel, int amplitude){
        if(state != GDMPState.RUNNING) return;
        double newSize = Math.sin(serverLevel.getGameTime() % 40 * Math.PI / 20) * amplitude + originSize;
        serverLevel.getWorldBorder().setSize(Math.clamp(newSize, 100, 10000));
    }

    public void handleModulated(ServerLevel serverLevel, int strength) {
        WorldBorder border = serverLevel.getWorldBorder();
        double currentSize = border.getSize();
        double targetSize = border.getLerpTarget();
        BorderStatus status = border.getStatus();

        if (GDMPState.RUNNING == state) {
            if (strength == 0) return;
            double desiredSize = 80.0 * strength + originSize;

            if (currentSize < desiredSize - 10 && Math.abs(targetSize - desiredSize) > 1.0) {
                border.lerpSizeBetween(currentSize, desiredSize, 4000L);
            }
            return;
        }

        if (currentSize > originSize && (status != BorderStatus.SHRINKING || Math.abs(targetSize - originSize) > 1.0)) {
            border.lerpSizeBetween(currentSize, originSize, 60 * 10 * 1000L);
        }
    }

    public void resetSize(ServerLevel serverLevel) {
        serverLevel.getWorldBorder().setSize(originSize);
    }
}
