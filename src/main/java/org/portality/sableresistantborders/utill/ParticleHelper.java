package org.portality.sableresistantborders.utill;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public class ParticleHelper {
    public static void spawnParticlesInCircle(int amount, double radius, double fattnes, ServerLevel serverLevel, Vec3 vec3, ParticleOptions options){
        double radDif = Math.PI * 2 / amount;

        for (int i = 0; i < amount; i++){
            double angle = radDif * i;

            double x = Math.sin(angle);
            double z = Math.cos(angle);

            serverLevel.sendParticles(
                    options,
                    vec3.x + x * radius, vec3.y, vec3.z + z * radius,
                    1,
                    fattnes, fattnes, fattnes,
                    0.01
            );
        }
    }

    public static void spawnRotatingParticlesInCircle(double radius, double fattnes, double degPerS,
                                                      ServerLevel serverLevel, Vec3 vec3, ParticleOptions options){
        spawnRotatingParticlesInCircle(radius, fattnes, degPerS, 0, serverLevel, vec3, options);
    }

    public static void spawnRotatingParticlesInCircle(double radius, double fattnes, double degPerS, int phase,
                                                      ServerLevel serverLevel, Vec3 vec3, ParticleOptions options){
        double degPerT = degPerS / 20;
        double angle = (serverLevel.getGameTime() + phase * 20) * Math.toRadians(degPerT);

        double x = Math.sin(angle);
        double z = Math.cos(angle);

        serverLevel.sendParticles(
                options,
                vec3.x + x * radius, vec3.y, vec3.z + z * radius,
                1,
                fattnes, fattnes, fattnes,
                0.01
        );
    }

    public static void drawLineBetweenPoints(Vec3 start, Vec3 end, int amount, ServerLevel serverLevel, ParticleOptions options){
        Vec3 lineVector = end.subtract(start);
        Vec3 curVector = new Vec3(0, 0, 0);
        Vec3 addedPerStep = lineVector.scale(1d/amount);

        for (int i = 0; i < amount; i++){
            Vec3 particleVec = start.add(curVector);

            serverLevel.sendParticles(
                    options,
                    particleVec.x, particleVec.y, particleVec.z,
                    1,
                    0, 0, 0,
                    0.01
            );

            curVector = curVector.add(addedPerStep);
        }
    }

    public static void drawMovingLineBetweenPoints(Vec3 start, Vec3 end, double speed, ServerLevel serverLevel, ParticleOptions options) {
        Vec3 lineVector = end.subtract(start);
        double length = lineVector.length();

        if (length < 1e-6 || speed <= 0) {
            return;
        }

        double blocksPerTick = speed / 20.0;

        int totalTicks = Math.max(1, (int) Math.round(length / blocksPerTick));

        long currentTick = serverLevel.getGameTime() % totalTicks;
        double progress = (double) currentTick / totalTicks;

        Vec3 particleVec = start.add(lineVector.scale(progress));

        serverLevel.sendParticles(
                options,
                particleVec.x, particleVec.y, particleVec.z,
                1,
                0.0, 0.0, 0.0,
                0.0
        );
    }

}
