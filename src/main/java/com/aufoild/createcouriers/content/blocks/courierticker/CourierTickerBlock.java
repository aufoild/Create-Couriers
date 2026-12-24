package com.aufoild.createcouriers.content.blocks.courierticker;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

public class CourierTickerBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<CourierTickerBlock> CODEC = simpleCodec(CourierTickerBlock::new);

    public CourierTickerBlock(Properties pProperties) {
        super(pProperties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return null;
    }
}
