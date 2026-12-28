package com.aufoild.createcouriers.content.blocks.mailbox;

import com.aufoild.createcouriers.CPBlockEntityTypes;
import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.network.CourierLinkedBehaviour;
import com.aufoild.createcouriers.content.network.CouriersNetwork;
import com.aufoild.createcouriers.content.network.NodeType;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.List;

public class MailboxBlockEntity extends PackagePortBlockEntity {
    public MailboxBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public CourierLinkedBehaviour link;
    private boolean failedLastExport;

    @Override
    public void initialize() {
        super.initialize();
        syncAddressToNetwork();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level.isClientSide())
            return;

        boolean prevFail = failedLastExport;
        tryPushingToAdjacentInventories();

        if (failedLastExport != prevFail)
            sendData();
    }

    @Override
    public void filterChanged() {
        super.filterChanged();
        syncAddressToNetwork();
    }

    public void syncAddressToNetwork() {
        if (level == null || level.isClientSide() || link == null || link.networkId == null)
            return;

        CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(link.networkId);
        if (network != null) {
            String current = addressFilter == null ? "" : addressFilter;
            GlobalPos gPos = GlobalPos.of(level.dimension(), worldPosition);
            if (!current.equals(network.mailboxes.get(gPos))) {
                network.mailboxes.put(gPos, current);
                CreateCouriers.COURIERS.markDirty();
            }
        }
    }

    public IItemHandler getItemHandler() {
        return this.itemHandler;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(link = new CourierLinkedBehaviour(this, NodeType.MAILBOX)); // TICKER или REGISTRY для других блоков
    }

    protected void tryPushingToAdjacentInventories() {
        failedLastExport = false;

        if (itemHandler == null || level == null)
            return;

        boolean empty = true;
        for (int i = 0; i < itemHandler.getSlots(); i++)
            if (!itemHandler.getStackInSlot(i)
                    .isEmpty())
                empty = false;
        if (empty)
            return;

        CouriersNetwork network = (link != null && link.networkId != null)
                ? CreateCouriers.COURIERS.couriersNetworks.get(link.networkId)
                : null;

        for (int i = 0; i < itemHandler.getSlots(); i++) {
            ItemStack stackInSlot = itemHandler.getStackInSlot(i);
            if (stackInSlot.isEmpty() || !PackageItem.isPackage(stackInSlot))
                continue;

            String pkgAddress = PackageItem.getAddress(stackInSlot);
            if (pkgAddress == null || pkgAddress.isBlank())
                continue;

            if (addressFilter != null && !addressFilter.isBlank() && PackageItem.matchAddress(stackInSlot, addressFilter)) {
                IItemHandler handler = getAdjacentInventory(Direction.DOWN);
                if (handler == null)
                    continue;

                ItemStack extracted = itemHandler.extractItem(i, 1, true);
                ItemStack remainder = ItemHandlerHelper.insertItemStacked(handler, extracted, false);

                if (remainder.isEmpty()) {
                    itemHandler.extractItem(i, 1, false);
                    level.blockEntityChanged(worldPosition);
                } else {
                    failedLastExport = true;
                }
                continue;
            }

            if (network != null) {
                network.tryScheduleDeliveryFrom(level, GlobalPos.of(level.dimension(), worldPosition), pkgAddress);
            }
        }
    }

    protected IItemHandler getAdjacentInventory(Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(worldPosition.relative(side));
        if (blockEntity == null || blockEntity instanceof MailboxBlockEntity)
            return null;
        return level.getCapability(Capabilities.ItemHandler.BLOCK, blockEntity.getBlockPos(), side.getOpposite());
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                CPBlockEntityTypes.PACKAGE_MAILBOX.get(),
                (be, context) -> be.itemHandler
        );
    }

    @Override
    protected void onOpenChange(boolean open) {
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof MailboxBlock))
            return;

        level.setBlockAndUpdate(worldPosition, state.setValue(MailboxBlock.OPEN, open));
        level.playSound(null, worldPosition, open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE,
                SoundSource.BLOCKS);
    }
}
