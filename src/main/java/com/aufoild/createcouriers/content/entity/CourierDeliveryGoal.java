package com.aufoild.createcouriers.content.entity;

import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.blocks.mailbox.MailboxBlockEntity;
import com.aufoild.createcouriers.content.equipment.сourierhat.CourierHatItem;
import com.aufoild.createcouriers.content.network.CourierHatEntry;
import com.aufoild.createcouriers.content.network.CouriersNetwork;
import com.aufoild.createcouriers.content.network.DeliveryState;
import com.aufoild.createcouriers.content.network.DeliveryTask;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import net.createmod.catnip.data.Glob;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.openjdk.nashorn.internal.objects.Global;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

public class CourierDeliveryGoal extends Goal {
    protected final PathfinderMob mob;
    protected int lostPackageTicks = 0;
    protected int pathRecalcCooldown = 0;
    protected int wanderCooldown = 0;
    private static final double TICKER_LOST_DISTANCE = 32;
    private static final double TICKER_DISTANCE = 20;
    @Nullable protected GlobalPos nearestTicker;

    public CourierDeliveryGoal(PathfinderMob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        CourierHatEntry entry = getActiveEntry();
        if (entry == null)
            return false;

        return entry.currentTaskId != null
                || mob.getTarget() == null
                || !mob.getTarget().isAlive()
                || !isNearTicker(TICKER_DISTANCE);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Nullable
    private CourierHatEntry getActiveEntry() {
        ItemStack head = mob.getItemBySlot(EquipmentSlot.HEAD);
        if (!(head.getItem() instanceof CourierHatItem))
            return null;
        UUID netId = CourierHatItem.getNetworkId(head);
        UUID hatId = CourierHatItem.getHatId(head);
        if (netId == null || hatId == null)
            return null;
        CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
        return network != null ? network.hats.get(hatId) : null;
    }

    @Override
    public void tick() {
        if (mob.level().isClientSide() || !(mob.level() instanceof ServerLevel serverLevel))
            return;

        ItemStack hatStack = mob.getItemBySlot(EquipmentSlot.HEAD);
        UUID netId = CourierHatItem.getNetworkId(hatStack);
        UUID hatId = CourierHatItem.getHatId(hatStack);
        if (netId == null || hatId == null)
            return;

        CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
        if (network == null)
            return;

        nearestTicker = getNearestTicker(serverLevel, network);

        CourierHatEntry entry = network.hats.get(hatId);
        if (entry == null)
            return;

        entry.lastKnownPos = GlobalPos.of(serverLevel.dimension(), mob.blockPosition());

        if (entry.currentTaskId == null) {
            tickWaiting(serverLevel, network);
            return;
        }

        DeliveryTask task = network.activeDeliveries.get(entry.currentTaskId);
        if (task == null) {
            entry.currentTaskId = null;
            return;
        }

        switch (task.state) {
            case PICKING_UP -> tickPickingUp(serverLevel, network, entry, task);
            case DELIVERING -> tickDelivering(serverLevel, network, entry, task);
            case RETURNING -> tickReturning(serverLevel, network, entry, task);
        }
    }

    @Nullable
    protected GlobalPos getNearestTicker(ServerLevel level, CouriersNetwork network){
        GlobalPos nearestTicker = null;
        double bestDist = Double.MAX_VALUE;
        for (GlobalPos tickerPos : network.tickers) {
            if (!tickerPos.dimension().equals(level.dimension()))
                continue;
            double d = tickerPos.pos().distSqr(mob.blockPosition());
            if (d < bestDist) {
                bestDist = d;
                nearestTicker = tickerPos;
            }
        }

        return nearestTicker;
    }

    protected boolean isNearTicker(double radius) {
        if (nearestTicker == null && mob.level() instanceof ServerLevel serverLevel) {
            ItemStack head = mob.getItemBySlot(EquipmentSlot.HEAD);
            UUID netId = CourierHatItem.getNetworkId(head);
            if (netId != null) {
                CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
                if (network != null) {
                    nearestTicker = getNearestTicker(serverLevel, network);
                }
            }
        }
        return nearestTicker != null
                && nearestTicker.dimension().equals(mob.level().dimension())
                && nearestTicker.pos().distSqr(mob.blockPosition()) <= radius * radius;
    }

    protected void tickWaiting(ServerLevel level, CouriersNetwork network) {
        if (nearestTicker == null) return;

        Vec3 tickerCenter = Vec3.atCenterOf(nearestTicker.pos());

        if (!isNearTicker(TICKER_LOST_DISTANCE)) {
            mob.setTarget(null);
            wanderCooldown = 0;
            moveTo(tickerCenter, 1.0);
            return;
        }

        if (mob.getNavigation().isDone() && --wanderCooldown <= 0) {
            wanderCooldown = 20 + level.random.nextInt(60);

            Vec3 randomTarget = DefaultRandomPos.getPosTowards(mob, 6, 3, tickerCenter, 0);
            if (randomTarget != null) {
                mob.getNavigation().moveTo(randomTarget.x, randomTarget.y, randomTarget.z, 0.85);
            }
        }
    }

    protected void tickPickingUp(ServerLevel level, CouriersNetwork network, CourierHatEntry entry, DeliveryTask task) {
        if (task.droppedPos != null && task.specificPackageId != null) {
            handlePickingUpDroppedPackage(level, network, entry, task);
            return;
        }

        if (!task.sourceMailbox.dimension().equals(level.dimension()))
            return;

        BlockPos boxPos = task.sourceMailbox.pos();
        Vec3 targetVec = Vec3.atCenterOf(boxPos);
        mob.getLookControl().setLookAt(targetVec);

        double dx = (boxPos.getX() + 0.5) - mob.getX();
        double dz = (boxPos.getZ() + 0.5) - mob.getZ();
        double dy = Math.abs((boxPos.getY() + 0.5) - (mob.getY() + mob.getBbHeight() * 0.5));
        double horizDistSqr = dx * dx + dz * dz;

        if (horizDistSqr > 4.0 || dy > 2.5) {
            if (!(mob.getNavigation().isDone() && horizDistSqr <= 7.84 && dy <= 2.5)) {
                moveTo(Vec3.atCenterOf(boxPos), 1.15);
                return;
            }
        }

        mob.getNavigation().stop();

        if (!(level.getBlockEntity(boxPos) instanceof MailboxBlockEntity mailbox)) {
            cancelTask(network, entry, task);
            return;
        }

        IItemHandler handler = mailbox.getItemHandler();
        if (handler == null) {
            cancelTask(network, entry, task);
            return;
        }

        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (stack.isEmpty() || !PackageItem.isPackage(stack))
                continue;

            String addr = PackageItem.getAddress(stack);
            if (addr != null && addr.trim().equalsIgnoreCase(task.targetAddress.trim())) {
                ItemStack extracted = handler.extractItem(i, 1, false);
                if (extracted.isEmpty() && handler instanceof IItemHandlerModifiable modifiable) {
                    extracted = stack.copyWithCount(1);
                    ItemStack remainder = stack.copy();
                    remainder.shrink(1);
                    modifiable.setStackInSlot(i, remainder);
                }

                if (!extracted.isEmpty()) {
                    mailbox.setChanged();
                    mailbox.sendData();

                    task.specificPackageId = UUID.randomUUID();
                    CompoundTag pkgTag = extracted.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                    pkgTag.putUUID("CourierPackageId", task.specificPackageId);
                    extracted.set(DataComponents.CUSTOM_DATA, CustomData.of(pkgTag));

                    mob.setItemSlot(EquipmentSlot.MAINHAND, extracted);
                    mob.setDropChance(EquipmentSlot.MAINHAND, 1.0f);
                    task.state = DeliveryState.DELIVERING;
                    CreateCouriers.COURIERS.markDirty();
                    level.playSound(null, boxPos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.7f, 1.0f);
                    return;
                }
            }
        }

        cancelTask(network, entry, task);
    }

    protected void tickDelivering(ServerLevel level, CouriersNetwork network, CourierHatEntry entry, DeliveryTask task) {
        ItemStack heldBox = mob.getMainHandItem();

        if (heldBox.isEmpty() || !PackageItem.isPackage(heldBox)) {
            task.droppedPos = GlobalPos.of(level.dimension(), mob.blockPosition());
            task.state = DeliveryState.PICKING_UP;
            CreateCouriers.COURIERS.markDirty();
            return;
        }

        MinecraftServer server = level.getServer();

        if (task.targetPlayer != null) {
            Entity targetEntity = CouriersNetwork.findEntityByUuid(server, task.targetPlayer);
            if (!(targetEntity instanceof Player targetPlayer) || !targetPlayer.level().dimension().equals(level.dimension())) {
                task.state = DeliveryState.RETURNING;
                CreateCouriers.COURIERS.markDirty();
                return;
            }

            Vec3 playerPos = targetPlayer.position();
            mob.getLookControl().setLookAt(targetPlayer);

            if (mob.position().distanceToSqr(playerPos) > 6.25) {
                moveTo(playerPos, 1.2);
                return;
            }

            mob.getNavigation().stop();
            if (!targetPlayer.getInventory().add(heldBox.copy())) {
                targetPlayer.drop(heldBox.copy(), false);
            }
            mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            completeTask(server, network, entry, task);
            return;
        }

        if (task.targetMailbox != null) {
            if (!task.targetMailbox.dimension().equals(level.dimension()))
                return;

            BlockPos targetPos = task.targetMailbox.pos();
            Vec3 targetVec = Vec3.atCenterOf(targetPos);
            mob.getLookControl().setLookAt(targetVec);
            double dx = (targetPos.getX() + 0.5) - mob.getX();
            double dz = (targetPos.getZ() + 0.5) - mob.getZ();
            double dy = Math.abs((targetPos.getY() + 0.5) - (mob.getY() + mob.getBbHeight() * 0.5));
            double horizDistSqr = dx * dx + dz * dz;

            if (horizDistSqr > 4.0 || dy > 2.5) {
                if (!(mob.getNavigation().isDone() && horizDistSqr <= 7.84 && dy <= 2.5)) {
                    moveTo(targetVec, 1.15);
                    return;
                }
            }

            mob.getNavigation().stop();

            if (!(level.getBlockEntity(targetPos) instanceof MailboxBlockEntity targetBox)
                    || targetBox.addressFilter == null
                    || !PackageItem.matchAddress(heldBox, targetBox.addressFilter)) {
                task.state = DeliveryState.RETURNING;
                CreateCouriers.COURIERS.markDirty();
                return;
            }

            IItemHandler targetHandler = targetBox.getItemHandler();
            if (targetHandler != null) {
                ItemStack toInsert = heldBox.copy();

                CompoundTag cleanTag = toInsert.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                cleanTag.remove("CourierPackageId");

                if (cleanTag.isEmpty()) {
                    toInsert.remove(DataComponents.CUSTOM_DATA);
                } else {
                    toInsert.set(DataComponents.CUSTOM_DATA, CustomData.of(cleanTag));
                }

                ItemStack remainder = ItemHandlerHelper.insertItemStacked(targetHandler, toInsert, false);

                if (!remainder.isEmpty() && targetHandler instanceof IItemHandlerModifiable modifiable) {
                    for (int i = 0; i < modifiable.getSlots(); i++) {
                        if (modifiable.getStackInSlot(i).isEmpty()) {
                            modifiable.setStackInSlot(i, toInsert);
                            remainder = ItemStack.EMPTY;
                            break;
                        }
                    }
                }

                if (remainder.isEmpty()) {
                    targetBox.setChanged();
                    targetBox.sendData();

                    mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                    level.playSound(null, targetPos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.7f, 1.2f);
                    completeTask(server, network, entry, task);
                }
            }

        }
    }

    protected void tickReturning(ServerLevel level, CouriersNetwork network, CourierHatEntry entry, DeliveryTask task) {
        ItemStack heldBox = mob.getMainHandItem();
        if (heldBox.isEmpty() || !PackageItem.isPackage(heldBox)) {
            cancelTask(network, entry, task);
            return;
        }
        if (!task.sourceMailbox.dimension().equals(level.dimension()))
            return;
        BlockPos sourcePos = task.sourceMailbox.pos();
        Vec3 sourceVec = Vec3.atCenterOf(sourcePos);
        mob.getLookControl().setLookAt(sourceVec);

        double dx = (sourcePos.getX() + 0.5) - mob.getX();
        double dz = (sourcePos.getZ() + 0.5) - mob.getZ();
        double dy = Math.abs((sourcePos.getY() + 0.5) - (mob.getY() + mob.getBbHeight() * 0.5));
        double horizDistSqr = dx * dx + dz * dz;

        if (horizDistSqr > 4.0 || dy > 2.5) {
            if (!(mob.getNavigation().isDone() && horizDistSqr <= 7.84 && dy <= 2.5)) {
                moveTo(sourceVec, 1.15);
                return;
            }
        }

        mob.getNavigation().stop();

        if (!(level.getBlockEntity(sourcePos) instanceof MailboxBlockEntity sourceBox)) {
            dropHeldPackage();
            cancelTask(network, entry, task);
            return;
        }

        IItemHandler handler = sourceBox.getItemHandler();
        if (handler != null) {
            ItemStack toInsert = heldBox.copy();
            CompoundTag cleanTag = toInsert.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            cleanTag.remove("CourierPackageId");

            if (cleanTag.isEmpty()) {
                toInsert.remove(DataComponents.CUSTOM_DATA);
            } else {
                toInsert.set(DataComponents.CUSTOM_DATA, CustomData.of(cleanTag));
            }

            ItemStack remainder = ItemHandlerHelper.insertItemStacked(handler, toInsert, false);
            if (remainder.isEmpty()) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                level.playSound(null, sourcePos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.7f, 1.0f);
                completeTask(level.getServer(), network, entry, task);
            }
        }
    }

    protected void handlePickingUpDroppedPackage(ServerLevel level, CouriersNetwork network, CourierHatEntry entry, DeliveryTask task) {
        if (!task.droppedPos.dimension().equals(level.dimension()))
            return;

        BlockPos dropPos = task.droppedPos.pos();
        Vec3 dropVec = Vec3.atCenterOf(dropPos);

        AABB searchArea = new AABB(dropVec, dropVec).inflate(6.0, 8.0, 6.0);
        List<PackageEntity> packages = level.getEntitiesOfClass(PackageEntity.class, searchArea, e -> {
            if (!e.isAlive() || e.box.isEmpty())
                return false;
            CompoundTag tag = e.box.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            return tag.hasUUID("CourierPackageId") && tag.getUUID("CourierPackageId").equals(task.specificPackageId);
        });

        if (packages.isEmpty()) {
            if (mob.position().distanceToSqr(dropVec) > 9.0) {
                moveTo(dropVec, 1.2);
                return;
            }
            if (++lostPackageTicks > 40) {
                lostPackageTicks = 0;
                cancelTask(network, entry, task);
            }
            return;
        }

        lostPackageTicks = 0;
        PackageEntity targetPackage = packages.getFirst();
        Vec3 pkgPos = targetPackage.position();

        double dx = pkgPos.x - mob.getX();
        double dz = pkgPos.z - mob.getZ();
        double horizDistSqr = dx * dx + dz * dz;

        if (horizDistSqr > 4.0) {
            moveTo(pkgPos, 1.2);
            return;
        }

        mob.getNavigation().stop();
        mob.setItemSlot(EquipmentSlot.MAINHAND, targetPackage.box.copy());
        mob.setDropChance(EquipmentSlot.MAINHAND, 1.0f);
        targetPackage.discard();

        task.droppedPos = null;
        task.state = DeliveryState.DELIVERING;
        CreateCouriers.COURIERS.markDirty();
        level.playSound(null, mob.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.7f, 1.0f);
    }

    protected void moveTo(Vec3 targetPos, double speedModifier) {
        if (--pathRecalcCooldown > 0)
            return;
        pathRecalcCooldown = 10;

        if (!(mob.level() instanceof ServerLevel serverLevel))
            return;

        Vec3 mobPos = mob.position();
        double dist = mobPos.distanceTo(targetPos);

        Vec3 stepTarget = targetPos;
        if (dist > 24.0) {
            Vec3 dir = targetPos.subtract(mobPos).normalize();
            stepTarget = mobPos.add(dir.scale(24.0));
            BlockPos stepBlock = BlockPos.containing(stepTarget.x, mobPos.y, stepTarget.z);

            if (!serverLevel.isLoaded(stepBlock)) {
                stepTarget = mobPos.add(dir.scale(8.0));
                stepBlock = BlockPos.containing(stepTarget.x, mobPos.y, stepTarget.z);
                if (!serverLevel.isLoaded(stepBlock)) {
                    if (mob.getNavigation().isInProgress()) {
                        mob.getNavigation().stop();
                    }
                    return;
                }
            }

            int surfaceY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, stepBlock.getX(), stepBlock.getZ());
            stepTarget = new Vec3(stepTarget.x, surfaceY, stepTarget.z);
        }

        mob.getNavigation().moveTo(stepTarget.x, stepTarget.y, stepTarget.z, speedModifier);
    }

    protected void completeTask(MinecraftServer server, CouriersNetwork network, CourierHatEntry entry, DeliveryTask task) {
        entry.currentTaskId = null;
        network.activeDeliveries.remove(task.id);
        CreateCouriers.COURIERS.markDirty();
//        network.onCourierBecameAvailable(server, entry);
    }
    protected void cancelTask(CouriersNetwork network, CourierHatEntry entry, DeliveryTask task) {
        entry.currentTaskId = null;
        network.activeDeliveries.remove(task.id);
        CreateCouriers.COURIERS.markDirty();
    }

    protected void dropHeldPackage() {
        ItemStack held = mob.getMainHandItem();
        if (!held.isEmpty() && PackageItem.isPackage(held)) {
            mob.spawnAtLocation(held.copy());
            mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    public static CourierDeliveryGoal createFor(PathfinderMob mob) {
        if (mob instanceof Creeper creeper) {
            return new CreeperCourierGoal(creeper);
        } else if (mob instanceof Cat cat) {
            return new CatCourierGoal(cat);
        } else if (mob instanceof Witch witch) {
            return new WitchCourierGoal(witch);
        }

        return new CourierDeliveryGoal(mob);
    }
}
