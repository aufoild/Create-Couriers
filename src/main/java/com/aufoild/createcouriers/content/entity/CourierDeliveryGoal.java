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
    protected static final double BOX_REACH_HORIZ = 2.0;
    protected static final double BOX_REACH_STUCK_HORIZ = 2.8;
    protected static final double BOX_REACH_VERT = 2.5;
    protected static final double PLAYER_REACH = 2.5;
    protected static final double DROPPED_ITEM_REACH = 2.0;
    protected static final double DROPPED_SEARCH_TRIGGER = 3.0;
    protected static final double DROPPED_SEARCH_HORIZ = 6.0;
    protected static final double DROPPED_SEARCH_VERT = 8.0;

    protected static final double TICKER_WANDER_RADIUS = 7.0;
    protected static final double TICKER_COMBAT_RADIUS = 8.0;
    protected static final double NAV_LONG_STEP = 24.0;
    protected static final double NAV_UNLOADED_STEP = 8.0;

    protected static final int STUCK_TIMEOUT_TICKS = 80;
    protected static final int STUCK_CHECK_INTERVAL = 20;
    protected static final double MIN_PROGRESS_DIST_SQR = 1;
    protected static final int LOST_PACKAGE_TIMEOUT = 40;
    protected static final int PATH_RECALC_INTERVAL = 25;
    protected static final int WANDER_MIN_DELAY = 20;
    protected static final int WANDER_MAX_EXTRA_DELAY = 60;

    protected static final double SPEED_WANDER = 0.85;
    protected static final double SPEED_RETURN_TICKER = 1.0;
    protected static final double SPEED_DELIVERY = 1.15;
    protected static final double SPEED_URGENT = 1.2;

    protected final PathfinderMob mob;
    protected int lostPackageTicks = 0;
    protected int pathRecalcCooldown = 0;
    protected int wanderCooldown = 0;
    protected int stuckTicks = 0;
    protected double lastProgressDistSqr = Double.MAX_VALUE;
    protected int progressCheckCooldown = 0;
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
                || !isNearTicker(TICKER_COMBAT_RADIUS);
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

    protected boolean isWithinBoxReach(BlockPos boxPos) {
        double dx = (boxPos.getX() + 0.5) - mob.getX();
        double dz = (boxPos.getZ() + 0.5) - mob.getZ();
        double dy = Math.abs((boxPos.getY() + 0.5) - (mob.getY() + mob.getBbHeight() * 0.5));
        double horizDistSqr = dx * dx + dz * dz;

        if (dy > BOX_REACH_VERT)
            return false;

        if (horizDistSqr <= BOX_REACH_HORIZ * BOX_REACH_HORIZ)
            return true;

        return mob.getNavigation().isDone() && horizDistSqr <= BOX_REACH_STUCK_HORIZ * BOX_REACH_STUCK_HORIZ;
    }

    protected boolean isStuckTowards(Vec3 targetVec) {
        if (--progressCheckCooldown > 0) {
            return stuckTicks >= STUCK_TIMEOUT_TICKS;
        }
        progressCheckCooldown = STUCK_CHECK_INTERVAL;

        double currentDistSqr = mob.position().distanceToSqr(targetVec);

        if (currentDistSqr < lastProgressDistSqr - MIN_PROGRESS_DIST_SQR) {
            lastProgressDistSqr = currentDistSqr;
            stuckTicks = 0;
        } else {
            stuckTicks += STUCK_CHECK_INTERVAL;
        }

        return stuckTicks >= STUCK_TIMEOUT_TICKS;
    }

    protected void resetStuckTracker() {
        stuckTicks = 0;
        lastProgressDistSqr = Double.MAX_VALUE;
        progressCheckCooldown = 0;
    }

    protected void tickWaiting(ServerLevel level, CouriersNetwork network) {
        if (nearestTicker == null)
            return;

        Vec3 tickerCenter = Vec3.atCenterOf(nearestTicker.pos());
        if (!isNearTicker(TICKER_WANDER_RADIUS)) {
            wanderCooldown = 0;
            moveTo(tickerCenter, SPEED_RETURN_TICKER);
            return;
        }

        if (mob.getNavigation().isDone() && --wanderCooldown <= 0) {
            wanderCooldown = WANDER_MIN_DELAY + level.random.nextInt(WANDER_MAX_EXTRA_DELAY);
            Vec3 randomTarget = DefaultRandomPos.getPosTowards(mob, (int) TICKER_WANDER_RADIUS - 1, 3, tickerCenter, Math.PI / 2.0);

            if (randomTarget != null) {
                mob.getNavigation().moveTo(randomTarget.x, randomTarget.y, randomTarget.z, SPEED_WANDER);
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

        if (!isWithinBoxReach(boxPos)) {
            if (isStuckTowards(targetVec)) {
                resetStuckTracker();
                cancelTask(network, entry, task);
                return;
            }

            moveTo(targetVec, SPEED_DELIVERY);
            return;
        }

        resetStuckTracker();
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

            if (addr != null && PackageItem.matchAddress(task.targetAddress, addr)) {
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

            if (mob.position().distanceToSqr(playerPos) > PLAYER_REACH * PLAYER_REACH) {
                if (isStuckTowards(playerPos)) {
                    resetStuckTracker();
                    task.state = DeliveryState.RETURNING;
                    CreateCouriers.COURIERS.markDirty();
                    return;
                }
                moveTo(playerPos, SPEED_URGENT);
                return;
            }

            resetStuckTracker();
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

            if (!isWithinBoxReach(targetPos)) {
                if (isStuckTowards(targetVec)) {
                    resetStuckTracker();
                    task.state = DeliveryState.RETURNING;
                    CreateCouriers.COURIERS.markDirty();
                    return;
                }

                moveTo(targetVec, SPEED_DELIVERY);
                return;
            }
            resetStuckTracker();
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
                ItemStack toInsert = cleanPackageIdTag(heldBox.copy());
                ItemStack remainder = insertIntoHandler(targetHandler, toInsert);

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

        if (!isWithinBoxReach(sourcePos)) {
            if (isStuckTowards(sourceVec)) {
                resetStuckTracker();
                dropHeldPackage();
                cancelTask(network, entry, task);
                return;
            }

            moveTo(sourceVec, SPEED_DELIVERY);
            return;
        }

        resetStuckTracker();
        mob.getNavigation().stop();

        if (!(level.getBlockEntity(sourcePos) instanceof MailboxBlockEntity sourceBox)) {
            dropHeldPackage();
            cancelTask(network, entry, task);
            return;
        }

        IItemHandler handler = sourceBox.getItemHandler();

        if (handler != null) {
            ItemStack toInsert = cleanPackageIdTag(heldBox.copy());
            ItemStack remainder = insertIntoHandler(handler, toInsert);

            if (remainder.isEmpty()) {
                sourceBox.setChanged();
                sourceBox.sendData();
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
        AABB searchArea = new AABB(dropVec, dropVec).inflate(DROPPED_SEARCH_HORIZ, DROPPED_SEARCH_VERT, DROPPED_SEARCH_HORIZ);
        List<PackageEntity> packages = level.getEntitiesOfClass(PackageEntity.class, searchArea, e -> {
            if (!e.isAlive() || e.box.isEmpty())
                return false;
            CompoundTag tag = e.box.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            return tag.hasUUID("CourierPackageId") && tag.getUUID("CourierPackageId").equals(task.specificPackageId);
        });

        if (packages.isEmpty()) {
            if (mob.position().distanceToSqr(dropVec) > DROPPED_SEARCH_TRIGGER * DROPPED_SEARCH_TRIGGER) {
                moveTo(dropVec, SPEED_URGENT);
                return;
            }
            if (++lostPackageTicks > LOST_PACKAGE_TIMEOUT) {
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

        if (horizDistSqr > DROPPED_ITEM_REACH * DROPPED_ITEM_REACH) {
            moveTo(pkgPos, SPEED_URGENT);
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
        if (!mob.getNavigation().isDone() && --pathRecalcCooldown > 0)
            return;

        pathRecalcCooldown = PATH_RECALC_INTERVAL;
        if (!(mob.level() instanceof ServerLevel serverLevel))
            return;

        Vec3 mobPos = mob.position();
        double dist = mobPos.distanceTo(targetPos);
        Vec3 stepTarget = targetPos;

        if (dist > NAV_LONG_STEP) {
            Vec3 dir = targetPos.subtract(mobPos).normalize();
            stepTarget = mobPos.add(dir.scale(NAV_LONG_STEP));
            BlockPos stepBlock = BlockPos.containing(stepTarget.x, mobPos.y, stepTarget.z);

            if (!serverLevel.isLoaded(stepBlock)) {
                stepTarget = mobPos.add(dir.scale(NAV_UNLOADED_STEP));
                stepBlock = BlockPos.containing(stepTarget.x, mobPos.y, stepTarget.z);

                if (!serverLevel.isLoaded(stepBlock)) {
                    if (mob.getNavigation().isInProgress()) {
                        mob.getNavigation().stop();
                    }

                    resetStuckTracker();
                    return;
                }
            }

            int surfaceY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, stepBlock.getX(), stepBlock.getZ());
            stepTarget = new Vec3(stepTarget.x, surfaceY, stepTarget.z);
        }

        mob.getNavigation().moveTo(stepTarget.x, stepTarget.y, stepTarget.z, speedModifier);
    }

    protected ItemStack cleanPackageIdTag(ItemStack stack) {
        CompoundTag cleanTag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        cleanTag.remove("CourierPackageId");

        if (cleanTag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(cleanTag));
        }

        return stack;
    }
    protected ItemStack insertIntoHandler(IItemHandler handler, ItemStack stack) {
        ItemStack remainder = ItemHandlerHelper.insertItemStacked(handler, stack, false);

        if (!remainder.isEmpty() && handler instanceof IItemHandlerModifiable modifiable) {
            for (int i = 0; i < modifiable.getSlots(); i++) {
                if (modifiable.getStackInSlot(i).isEmpty()) {
                    modifiable.setStackInSlot(i, stack);
                    return ItemStack.EMPTY;
                }
            }
        }
        return remainder;
    }

    protected void completeTask(MinecraftServer server, CouriersNetwork network, CourierHatEntry entry, DeliveryTask task) {
        entry.currentTaskId = null;
        network.activeDeliveries.remove(task.id);
        CreateCouriers.COURIERS.markDirty();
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
