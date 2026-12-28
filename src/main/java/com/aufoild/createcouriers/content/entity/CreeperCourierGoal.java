package com.aufoild.createcouriers.content.entity;

import com.aufoild.createcouriers.content.network.CourierHatEntry;
import com.aufoild.createcouriers.content.network.CouriersNetwork;
import com.aufoild.createcouriers.content.network.DeliveryState;
import com.aufoild.createcouriers.content.network.DeliveryTask;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.monster.Creeper;

public class CreeperCourierGoal extends CourierDeliveryGoal {
    public CreeperCourierGoal(Creeper creeper) {
        super(creeper);
    }

    @Override
    protected void completeTask(MinecraftServer server, CouriersNetwork network, CourierHatEntry entry, DeliveryTask task) {
        if (task.state == DeliveryState.DELIVERING && mob instanceof Creeper mob) {
            super.completeTask(server, network, entry, task);
            mob.ignite();
            return;
        }
        super.completeTask(server, network, entry, task);
    }
}
