package com.aufoild.createcouriers;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.UUID;

public class CPDataComponents {
    private static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CreateCouriers.MOD_ID);

//    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> NETWORK_ID =
//            DATA_COMPONENTS.registerComponentType("network_id", builder -> builder
//                    .persistent(UUIDUtil.CODEC)
//                    .networkSynchronized(UUIDUtil.STREAM_CODEC));
//
//    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> HAT_ID =
//            DATA_COMPONENTS.registerComponentType("hat_id", builder -> builder
//                    .persistent(UUIDUtil.CODEC)
//                    .networkSynchronized(UUIDUtil.STREAM_CODEC));

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
    }
}
