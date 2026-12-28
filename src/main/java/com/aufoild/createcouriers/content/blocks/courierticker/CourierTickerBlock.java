package com.aufoild.createcouriers.content.blocks.courierticker;

import com.aufoild.createcouriers.CPBlockEntityTypes;
import com.aufoild.createcouriers.CPPartialModels;
import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.equipment.сourierhat.CourierHatItem;
import com.aufoild.createcouriers.content.network.CourierLinkedBlockItem;
import com.aufoild.createcouriers.foundation.utility.CreateCouriersLang;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.block.IBE;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class CourierTickerBlock extends HorizontalDirectionalBlock implements IBE<CourierTickerBlockEntity> {
    public CourierTickerBlock(Properties pProperties) {
        super(pProperties);
    }

    public Class<CourierTickerBlockEntity> getBlockEntityClass() {
        return CourierTickerBlockEntity.class;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Direction facing = pContext.getHorizontalDirection()
                .getOpposite();
        boolean reverse = pContext.getPlayer() != null && pContext.getPlayer()
                .isShiftKeyDown();
        return super.getStateForPlacement(pContext).setValue(FACING, reverse ? facing.getOpposite() : facing);
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder.add(FACING));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.getItem() instanceof CourierLinkedBlockItem || stack.getItem() instanceof CourierHatItem)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        return onBlockEntityUseItemOn(level, pos, stbe -> {
            if (!stbe.link.mayInteractMessage(player))
                return ItemInteractionResult.SUCCESS;

//            if (player instanceof ServerPlayer sp) {
//                if (stbe.isKeeperPresent())
//                    sp.openMenu(stbe.new CategoryMenuProvider(), stbe.getBlockPos());
//                else
//                    CreateCouriersLang.translate("courier_ticker.keeper_missing")
//                            .sendStatus(player);
//            }

            return ItemInteractionResult.SUCCESS;
        });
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
