package com.aufoild.createcouriers.content.blocks.addressregistry;

import com.aufoild.createcouriers.CPBlockEntityTypes;
import com.aufoild.createcouriers.content.equipment.сourierhat.CourierHatItem;
import com.aufoild.createcouriers.content.network.CourierLinkedBlockItem;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

public class AddressRegistryBlock extends HorizontalDirectionalBlock implements IBE<AddressRegistryBlockEntity> {
    public AddressRegistryBlock(Properties pProperties) {
        super(pProperties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer != null) {
            withBlockEntityDo(level, pos, be -> {
                if (be.link != null) {
                    be.link.placedBy = placer.getUUID();
                }
            });
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.getItem() instanceof CourierLinkedBlockItem)
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;

        if (stack.getItem() instanceof CourierHatItem)
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;

        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    public Class<AddressRegistryBlockEntity> getBlockEntityClass() {
        return AddressRegistryBlockEntity.class;
    }

    public BlockEntityType<? extends AddressRegistryBlockEntity> getBlockEntityType() {
        return CPBlockEntityTypes.ADDRESS_REGISTRY.get();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return onBlockEntityUse(level, pos, be -> be.useTest(player));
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
