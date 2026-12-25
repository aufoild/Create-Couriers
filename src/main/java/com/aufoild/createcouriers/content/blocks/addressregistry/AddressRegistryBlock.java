package com.aufoild.createcouriers.content.blocks.addressregistry;

import com.aufoild.createcouriers.CPBlockEntityTypes;
import com.aufoild.createcouriers.content.blocks.mailbox.MailboxBlockEntity;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class AddressRegistryBlock extends HorizontalDirectionalBlock implements IBE<AddressRegistryBlockEntity> {
    public AddressRegistryBlock(Properties pProperties) {
        super(pProperties);
    }

    public Class<AddressRegistryBlockEntity> getBlockEntityClass() {
        return AddressRegistryBlockEntity.class;
    }

    public BlockEntityType<? extends AddressRegistryBlockEntity> getBlockEntityType() {
        return CPBlockEntityTypes.ADDRESS_REGISTRY.get();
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
