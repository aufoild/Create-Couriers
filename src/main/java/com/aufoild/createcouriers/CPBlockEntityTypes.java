package com.aufoild.createcouriers;

import com.aufoild.createcouriers.content.blocks.homemailbox.HomePostboxBlockEntity;
import com.aufoild.createcouriers.content.blocks.homemailbox.HomePostboxRenderer;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

import static com.aufoild.createcouriers.CreateCouriers.REGISTRATE;

public class CPBlockEntityTypes {

    public static final BlockEntityEntry<HomePostboxBlockEntity> PACKAGE_HOME_POSTBOX = REGISTRATE
            .blockEntity("package_home_postbox", HomePostboxBlockEntity::new)
            .validBlocks(CPBlocks.PACKAGE_HOME_POSTBOX)
            .renderer(() -> HomePostboxRenderer::new)
            .register();

    public static void register() {
    }
}
