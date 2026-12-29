package com.aufoild.createcouriers.content.blocks.courierticker;

import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.network.CourierLinkedBehaviour;
import com.aufoild.createcouriers.content.network.CouriersNetwork;
import com.aufoild.createcouriers.content.network.NodeType;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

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

    public InteractionResult useTest(Player player) {
        if (level == null || level.isClientSide())
            return InteractionResult.SUCCESS;

        if (!link.mayInteractMessage(player))
            return InteractionResult.SUCCESS;

        if (link == null || link.networkId == null)
            return InteractionResult.PASS;

        CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(link.networkId);
        if (network == null)
            return InteractionResult.PASS;

        network.locked = !CreateCouriers.COURIERS.isLocked(network.id);
        CreateCouriers.COURIERS.markDirty();
        CreateCouriers.LOGGER.info("Locked state: " + network.locked);

        if (network.locked){
            level.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.6f, 1.2f);
        } else {
            level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.6f, 1.0f);
        }

        return InteractionResult.SUCCESS;
    }

    public boolean isKeeperPresent() {
        for (int yOffset : Iterate.zeroAndOne) {
            for (Direction side : Iterate.horizontalDirections) {
                BlockPos seatPos = worldPosition.below(yOffset)
                        .relative(side);
                for (SeatEntity seatEntity : level.getEntitiesOfClass(SeatEntity.class, new AABB(seatPos)))
                    if (seatEntity.isVehicle())
                        return true;
                if (yOffset == 0 && AllBlockEntityTypes.HEATER.is(level.getBlockEntity(seatPos)))
                    return true;
            }
        }
        return false;
    }
}
