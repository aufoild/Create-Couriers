package com.aufoild.createcouriers;

import com.aufoild.createcouriers.content.blocks.courierticker.CourierTickerBlock;
import com.aufoild.createcouriers.content.blocks.homemailbox.HomePostboxBlock;
import com.simibubi.create.content.logistics.packagePort.PackagePortItem;
import com.simibubi.create.foundation.data.AssetLookup;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.generators.ModelFile;

import static com.aufoild.createcouriers.CreateCouriers.REGISTRATE;
import static com.simibubi.create.foundation.data.TagGen.axeOnly;

public class CPBlocks {
    public static final BlockEntry<CourierTickerBlock> COURIER_TICKER = REGISTRATE.block("courier_ticker", CourierTickerBlock::new)
            .simpleItem()
            .register();

    public static final BlockEntry<HomePostboxBlock> PACKAGE_HOME_POSTBOX =
            REGISTRATE.block("package_home_postbox", HomePostboxBlock::new)
                    .initialProperties(SharedProperties::wooden)
                    .transform(axeOnly())
                    .simpleItem()
                    .register();

    public static void register() {
    }
}
