package com.aufoild.createcouriers.content.blocks.addressregistry;

import com.aufoild.createcouriers.CPBlockEntityTypes;
import com.aufoild.createcouriers.content.network.CourierLinkedBehaviour;
import com.aufoild.createcouriers.content.network.NodeType;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.logistics.packagerLink.WiFiParticle;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class AddressRegistryBlockEntity extends SmartBlockEntity {
    public CourierLinkedBehaviour link;

    public AddressRegistryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(link = new CourierLinkedBehaviour(this, NodeType.REGISTRY));
    }
}
