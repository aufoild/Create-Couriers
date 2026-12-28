package com.aufoild.createcouriers.content.entity;

import com.aufoild.createcouriers.content.network.CourierHatEntry;
import com.aufoild.createcouriers.content.network.CouriersNetwork;
import com.aufoild.createcouriers.content.network.DeliveryState;
import com.aufoild.createcouriers.content.network.DeliveryTask;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;

public class CreeperCourierGoal extends CourierDeliveryGoal {
    public CreeperCourierGoal(Creeper creeper) {
        super(creeper);
    }

    @Override
    protected void completeTask(MinecraftServer server, CouriersNetwork network, CourierHatEntry entry, DeliveryTask task) {
        if (task.state == DeliveryState.DELIVERING && mob instanceof Creeper mob) {
            super.completeTask(server, network, entry, task);
            ItemStack held = mob.getItemBySlot(EquipmentSlot.HEAD);
            if (!held.isEmpty()) {
                mob.spawnAtLocation(held.copy());
                mob.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            }
            mob.ignite();
            return;
        }
        super.completeTask(server, network, entry, task);
    }
}
