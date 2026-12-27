package com.aufoild.createcouriers.content.blocks.courierticker;

import com.aufoild.createcouriers.CPBlockEntityTypes;
import com.aufoild.createcouriers.CPPartialModels;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.block.IBE;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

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

    @OnlyIn(Dist.CLIENT)
    public PartialModel getHat(Level level, BlockPos pos, LivingEntity entity) {
        return CPPartialModels.COURIER_HAT;
    }
}
