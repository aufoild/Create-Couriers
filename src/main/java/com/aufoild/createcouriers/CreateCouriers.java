package com.aufoild.createcouriers;

import com.aufoild.createcouriers.content.network.GlobalCouriersManager;
import com.aufoild.createcouriers.infrastructure.data.CreateCouriersDatagen;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;

@Mod(CreateCouriers.MOD_ID)
public class CreateCouriers {
    public static final String MOD_ID = "createcouriers";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(MOD_ID);
    public static final GlobalCouriersManager COURIERS = new GlobalCouriersManager();

    public CreateCouriers(IEventBus modEventBus, ModContainer modContainer) {
        REGISTRATE.registerEventListeners(modEventBus);

        CPCreativeTabs.register(modEventBus);
        REGISTRATE.defaultCreativeTab(CPCreativeTabs.BASE_CREATIVE_TAB.getKey());

        CPDataComponents.register(modEventBus);
        CPPartialModels.init();
        CPBlockEntityTypes.register();
        CPBlocks.register();
        CPItems.register();

        modEventBus.addListener(EventPriority.HIGHEST, CreateCouriersDatagen::gatherDataHighPriority);
        modEventBus.addListener(EventPriority.LOWEST, CreateCouriersDatagen::gatherData);
    }

    static {
        REGISTRATE.setTooltipModifierFactory(item -> new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                .andThen(TooltipModifier.mapNull(KineticStats.create(item))));
    }

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
