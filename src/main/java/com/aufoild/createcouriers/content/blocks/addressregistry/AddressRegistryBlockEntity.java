package com.aufoild.createcouriers.content.blocks.addressregistry;

import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.network.CourierLinkedBehaviour;
import com.aufoild.createcouriers.content.network.CouriersNetwork;
import com.aufoild.createcouriers.content.network.NodeType;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

public class AddressRegistryBlockEntity extends SmartBlockEntity {
    public CourierLinkedBehaviour link;

    public AddressRegistryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public InteractionResult use(Player player) {
        if (level == null || level.isClientSide())
            return InteractionResult.SUCCESS;

        if (link == null || link.networkId == null)
            return InteractionResult.PASS;

        if (!link.mayInteractMessage(player))
            return InteractionResult.SUCCESS;

        CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(link.networkId);
        if (network == null)
            return InteractionResult.PASS;

        UUID playerId = player.getUUID();
        boolean registered = network.playerInNetwork(playerId);

        if (registered) {
            network.unregisterPlayer(playerId);
            level.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.6f, 1.2f);
        } else {
            boolean mayInteract = link.mayInteractMessage(player);
            if (!mayInteract) {
                return InteractionResult.SUCCESS;
            }

            network.registerPlayer(playerId);
            level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.6f, 1.0f);
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(link = new CourierLinkedBehaviour(this, NodeType.REGISTRY));
    }
}
