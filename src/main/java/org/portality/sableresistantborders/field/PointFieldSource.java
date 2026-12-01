package org.portality.sableresistantborders.field;

import net.minecraft.world.phys.Vec3;

public class PointFieldSource {
    private Vec3 position;
    private double intensity;
    private double range = 3;


    public PointFieldSource(Vec3 position, double intensity) {
        this.position = position;
        this.intensity = intensity;
    }

    public PointFieldSource(Vec3 position, double strength, double radius) {
        this.position = position;
        this.intensity = strength;
        this.range = radius;
    }

    public double getIntensityAt(Vec3 position){
        double distance = this.position.subtract(position).length();
        if(distance > range) return 0;

        distance = Math.max(distance, 1);

        if(Double.isNaN(Math.sqrt(distance))) return 0;
        if(Double.isInfinite(Math.sqrt(distance))) return 0;

        return intensity / distance;
    }

    public Vec3 getPosition() {
        return position;
    }

    public void setPosition(Vec3 position) {
        this.position = position;
    }

    public double getIntensity() {
        return intensity;
    }
}
