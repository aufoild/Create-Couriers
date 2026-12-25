package com.aufoild.createcouriers.content.events;

import com.aufoild.createcouriers.content.network.CourierLinkedClientHandler;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedClientHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import static net.createmod.ponder.PonderClient.isGameActive;

@EventBusSubscriber(Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void onTickPre(ClientTickEvent.Pre event) {
        onTick(true);
    }

    @SubscribeEvent
    public static void onTickPost(ClientTickEvent.Post event) {
        onTick(false);
    }

    public static void onTick(boolean isPreEvent) {
        if (!isGameActive())
            return;

        Level world = Minecraft.getInstance().level;
//        if (isPreEvent) {
//            LinkedControllerClientHandler.tick();
//            ControlsHandler.tick();
//            AirCurrent.Client.tickClientPlayerSounds();
//            return;
//        }

//        SoundScapes.tick();
//
//        CreateClient.SCHEMATIC_SENDER.tick();
//        CreateClient.SCHEMATIC_AND_QUILL_HANDLER.tick();
//        CreateClient.GLUE_HANDLER.tick();
//        CreateClient.SCHEMATIC_HANDLER.tick();
//        CreateClient.ZAPPER_RENDER_HANDLER.tick();
//        CreateClient.POTATO_CANNON_RENDER_HANDLER.tick();
//        CreateClient.SOUL_PULSE_EFFECT_HANDLER.tick(world);
//        CreateClient.RAILWAYS.clientTick();
//
//        ContraptionHandler.tick(world);
//        CapabilityMinecartController.tick(world);
//        CouplingPhysics.tick(world);

        CourierLinkedClientHandler.tick();
    }

}
