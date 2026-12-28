package com.aufoild.createcouriers.foundation.events;

import com.aufoild.createcouriers.content.equipment.hats.CreateCourierHatArmorLayer;
import com.aufoild.createcouriers.content.logistics.box.PackageHandLayer;
import com.aufoild.createcouriers.content.network.CourierLinkedClientHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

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

        CourierLinkedClientHandler.tick();
    }

    @SubscribeEvent
    public static void addEntityRendererLayers(EntityRenderersEvent.AddLayers event) {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance()
                .getEntityRenderDispatcher();
        CreateCourierHatArmorLayer.registerOnAll(dispatcher);
        PackageHandLayer.registerOnAll(dispatcher);
    }
}