package com.aufoild.createcouriers.content.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

public class WitchCourierGoal extends CourierDeliveryGoal {

    private static final double DISTANCE_THRESHOLD = 32.0;
    private static final double DISTANCE_THRESHOLD_SQR = DISTANCE_THRESHOLD * DISTANCE_THRESHOLD;
    private static final int SPEED_DURATION_TICKS = 200;
    private static final int SPEED_AMPLIFIER = 1;

    private int drinkCooldown = 0;

    public WitchCourierGoal(PathfinderMob mob) {
        super(mob);
    }

    @Override
    protected void moveTo(Vec3 targetPos, double speedModifier) {
        if (drinkCooldown > 0) {
            drinkCooldown--;
        }

        if (mob.level() instanceof ServerLevel level
                && drinkCooldown <= 0
                && !mob.hasEffect(MobEffects.MOVEMENT_SPEED)
                && mob.position().distanceToSqr(targetPos) >= DISTANCE_THRESHOLD_SQR) {

            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SPEED_DURATION_TICKS, SPEED_AMPLIFIER));
            level.playSound(null, mob.blockPosition(), SoundEvents.WITCH_DRINK, SoundSource.NEUTRAL, 1.0f, 1.0f);
            drinkCooldown = 60;
        }

        super.moveTo(targetPos, speedModifier);
    }
}