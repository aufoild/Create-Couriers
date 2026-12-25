package com.aufoild.createcouriers.content.blocks.courierticker;

import com.aufoild.createcouriers.CPBlockEntityTypes;
import com.aufoild.createcouriers.content.blocks.addressregistry.AddressRegistryBlockEntity;
import com.aufoild.createcouriers.content.network.CourierLinkedBehaviour;
import com.aufoild.createcouriers.content.network.NodeType;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class CourierTickerBlockEntity extends SmartBlockEntity {
    public CourierLinkedBehaviour link;

    public CourierTickerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(link = new CourierLinkedBehaviour(this, NodeType.TICKER));
    }
}
