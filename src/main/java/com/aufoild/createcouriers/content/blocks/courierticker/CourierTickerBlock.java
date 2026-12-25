package com.aufoild.createcouriers.content.blocks.courierticker;

import com.aufoild.createcouriers.CPBlockEntityTypes;
import com.aufoild.createcouriers.content.blocks.addressregistry.AddressRegistryBlockEntity;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CourierTickerBlock extends HorizontalDirectionalBlock implements IBE<CourierTickerBlockEntity> {
    public CourierTickerBlock(Properties pProperties) {
        super(pProperties);
    }

    public Class<CourierTickerBlockEntity> getBlockEntityClass() {
        return CourierTickerBlockEntity.class;
    }

    public BlockEntityType<? extends CourierTickerBlockEntity> getBlockEntityType() {
        return CPBlockEntityTypes.COURIER_TICKER.get();
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pMovedByPiston) {
        IBE.onRemove(pState, pLevel, pPos, pNewState);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return null;
    }
}
