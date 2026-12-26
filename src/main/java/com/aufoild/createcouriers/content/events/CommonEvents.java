package com.aufoild.createcouriers.content.events;

import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.items.сourierhat.CourierHatItem;
import com.aufoild.createcouriers.content.network.CourierHatEntry;
import com.aufoild.createcouriers.content.network.CouriersNetwork;
import com.aufoild.createcouriers.content.network.HatStatus;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.UUID;

@EventBusSubscriber
public class CommonEvents {
    @SubscribeEvent
    public static void onServerWorldTick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
        Level world = event.getLevel();
        if (world.isClientSide())
            return;
        CreateCouriers.COURIERS.tick(world);
    }

    @SubscribeEvent
    public static void onLoadWorld(LevelEvent.Load event) {
        LevelAccessor world = event.getLevel();
        CreateCouriers.COURIERS.levelLoaded(world);
    }

    @SubscribeEvent
    public static void onContainerOpen(net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open event) {
        CourierHatItem.onContainerOpen(event);
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        CourierHatItem.onEntityJoinLevel(event);
    }

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        CourierHatItem.onEntityLeaveLevel(event);
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        CourierHatItem.onEquipmentChange(event);
    }
}
