package com.aufoild.createcouriers.foundation.events;

import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.blocks.mailbox.MailboxBlockEntity;
import com.aufoild.createcouriers.content.equipment.сourierhat.CourierHatItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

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

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        CourierHatItem.onEntityInteract(event);
    }

    @SubscribeEvent
    public static void onEnderTeleport(EntityTeleportEvent.EnderEntity event) {
        CourierHatItem.onEnderTeleport(event);
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        MailboxBlockEntity.registerCapabilities(event);
    }

//    @SubscribeEvent public static void onLivingDeath(LivingDeathEvent event) {
//        CourierHatItem.onLivingDeath(event);
//    }

//    @SubscribeEvent
//    public static void onMobGriefing(EntityMobGriefingEvent event) {
//        CourierHatItem.onMobGriefing(event);
//    }
}
