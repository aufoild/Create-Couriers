package com.aufoild.createcouriers.content.entity;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;

public class VillagerCourierGoal extends CourierDeliveryGoal {
    public VillagerCourierGoal(PathfinderMob mob) {
        super(mob);
        mob.goalSelector.addGoal(1, new OpenDoorGoal(mob, true));
    }
}
