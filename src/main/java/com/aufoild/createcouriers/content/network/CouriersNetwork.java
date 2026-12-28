package com.aufoild.createcouriers.content.network;

import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.blocks.mailbox.MailboxBlockEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;

public class CouriersNetwork {
    public UUID id;
    public UUID owner;
    public boolean locked;

    public Map<GlobalPos, String> mailboxes = new HashMap<>();
    public Set<GlobalPos> tickers;
    public Set<GlobalPos> addressRegistries;
    public Map<UUID, CourierHatEntry> hats;
    public Set<UUID> registeredPlayers;

    public Map<UUID, DeliveryTask> activeDeliveries;

    public CouriersNetwork(UUID networkId) {
        id = networkId;
        owner = null;
        locked = false;
        mailboxes = new HashMap<>();
        tickers = new HashSet<>();
        addressRegistries = new HashSet<>();
        hats = new HashMap<>();
        registeredPlayers = new HashSet<>();
        activeDeliveries = new HashMap<>();
    }

    public CompoundTag write(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);

        if (owner != null)
            tag.putUUID("Owner", owner);

        tag.putBoolean("Locked", locked);

        tag.put("Mailboxes", NBTHelper.writeCompoundList(mailboxes.entrySet(), e -> {
            CompoundTag nbt = new CompoundTag();
            nbt.put("Pos", NbtUtils.writeBlockPos(e.getKey().pos()));
            if (e.getKey().dimension() != Level.OVERWORLD)
                NBTHelper.writeResourceLocation(nbt, "Dim", e.getKey().dimension().location());
            nbt.putString("Addr", e.getValue());
            return nbt;
        }));

        tag.put("Tickers", NBTHelper.writeCompoundList(tickers, p -> {
            CompoundTag nbt = new CompoundTag();
            nbt.put("Pos", NbtUtils.writeBlockPos(p.pos()));
            if (p.dimension() != Level.OVERWORLD)
                NBTHelper.writeResourceLocation(nbt, "Dim", p.dimension().location());
            return nbt;
        }));

        tag.put("Registries", NBTHelper.writeCompoundList(addressRegistries, p -> {
            CompoundTag nbt = new CompoundTag();
            nbt.put("Pos", NbtUtils.writeBlockPos(p.pos()));
            if (p.dimension() != Level.OVERWORLD)
                NBTHelper.writeResourceLocation(nbt, "Dim", p.dimension().location());
            return nbt;
        }));

        tag.put("Hats", NBTHelper.writeCompoundList(hats.values(), CourierHatEntry::write));

        tag.put("Players", NBTHelper.writeCompoundList(registeredPlayers, uuid -> {
            CompoundTag nbt = new CompoundTag();
            nbt.putUUID("Id", uuid);
            return nbt;
        }));

        tag.put("Deliveries", NBTHelper.writeCompoundList(activeDeliveries.values(), tg -> tg.write(registries)));
        return tag;
    }

    public static CouriersNetwork read(CompoundTag tag, HolderLookup.Provider registries) {
        CouriersNetwork network = new CouriersNetwork(tag.getUUID("Id"));
        network.owner = tag.contains("Owner") ? tag.getUUID("Owner") : null;
        network.locked = tag.getBoolean("Locked");

        NBTHelper.iterateCompoundList(tag.getList("Mailboxes", Tag.TAG_COMPOUND), nbt -> {
            GlobalPos gPos = GlobalPos.of(nbt.contains("Dim")
                    ? ResourceKey.create(Registries.DIMENSION, NBTHelper.readResourceLocation(nbt, "Dim"))
                    : Level.OVERWORLD, NBTHelper.readBlockPos(nbt, "Pos"));
            network.mailboxes.put(gPos, nbt.getString("Addr"));
        });

        NBTHelper.iterateCompoundList(tag.getList("Tickers", Tag.TAG_COMPOUND), nbt -> {
            network.tickers.add(GlobalPos.of(nbt.contains("Dim")
                    ? ResourceKey.create(Registries.DIMENSION, NBTHelper.readResourceLocation(nbt, "Dim"))
                    : Level.OVERWORLD, NBTHelper.readBlockPos(nbt, "Pos")));
        });

        NBTHelper.iterateCompoundList(tag.getList("Registries", Tag.TAG_COMPOUND), nbt -> {
            network.addressRegistries.add(GlobalPos.of(nbt.contains("Dim")
                    ? ResourceKey.create(Registries.DIMENSION, NBTHelper.readResourceLocation(nbt, "Dim"))
                    : Level.OVERWORLD, NBTHelper.readBlockPos(nbt, "Pos")));
        });

        NBTHelper.iterateCompoundList(tag.getList("Hats", Tag.TAG_COMPOUND), c -> {
            CourierHatEntry entry = CourierHatEntry.read(c);
            network.hats.put(entry.hatId, entry);
        });

        NBTHelper.iterateCompoundList(tag.getList("Players", Tag.TAG_COMPOUND), nbt -> {
            network.registeredPlayers.add(nbt.getUUID("Id"));
        });

        NBTHelper.iterateCompoundList(tag.getList("Deliveries", Tag.TAG_COMPOUND), c -> {
            DeliveryTask task = DeliveryTask.read(c, registries);
            network.activeDeliveries.put(task.id, task);
        });

        return network;
    }

    public void tick(Level level) {
        if (level.isClientSide() || level.dimension() != Level.OVERWORLD)
            return;

        activeDeliveries.values().removeIf(task -> task.tick(level, this));
    }

    @Nullable
    private CourierHatEntry findAvailableCourier(MinecraftServer server, GlobalPos sourcePos) {
        CourierHatEntry best = null;
        double bestDistSqr = Double.MAX_VALUE;

        for (CourierHatEntry entry : hats.values()) {
            if (entry.wearerUuid == null || entry.currentTaskId != null)
                continue;

            GlobalPos courierPos = entry.lastKnownPos;
            Entity entity = findEntityByUuid(server, entry.wearerUuid);
            if (entity != null) {
                courierPos = GlobalPos.of(entity.level().dimension(), entity.blockPosition());
            }

            if (courierPos == null || !courierPos.dimension().equals(sourcePos.dimension()))
                continue;

            double distSqr = courierPos.pos().distSqr(sourcePos.pos());
            if (distSqr < bestDistSqr) {
                bestDistSqr = distSqr;
                best = entry;
            }
        }
        return best;
    }

    @Nullable
    public GlobalPos findMailboxByAddress(MinecraftServer server, GlobalPos sourcePos, String targetAddress) {
        GlobalPos bestMailbox = null;
        double bestDistSqr = Double.MAX_VALUE;

        for (Map.Entry<GlobalPos, String> entry : mailboxes.entrySet()) {
            GlobalPos pos = entry.getKey();
            if (pos.equals(sourcePos))
                continue;

            String boxAddress = entry.getValue();
            if (boxAddress == null || boxAddress.isBlank())
                continue;

            if (PackageItem.matchAddress(targetAddress, boxAddress)) {
                if (pos.dimension().equals(sourcePos.dimension())) {
                    double distSqr = pos.pos().distSqr(sourcePos.pos());
                    if (distSqr < bestDistSqr) {
                        bestDistSqr = distSqr;
                        bestMailbox = pos;
                    }
                } else if (bestMailbox == null) {
                    bestMailbox = pos;
                }
            }
        }

        return bestMailbox;
    }

    @Nullable
    public static Entity findEntityByUuid(MinecraftServer server, @Nullable UUID uuid) {
        if (uuid == null || server == null)
            return null;

        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        if (player != null)
            return player;

        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity != null)
                return entity;
        }

        return null;
    }

    private boolean hasUnclaimedPackage(MinecraftServer server, GlobalPos sourcePos, String targetAddress) {
        ServerLevel sourceLevel = server.getLevel(sourcePos.dimension());
        if (sourceLevel == null || !(sourceLevel.getBlockEntity(sourcePos.pos()) instanceof MailboxBlockEntity mailbox))
            return false;

        int packagesInBox = 0;
        for (int i = 0; i < mailbox.getItemHandler().getSlots(); i++) {
            ItemStack stack = mailbox.getItemHandler().getStackInSlot(i);
            if (!stack.isEmpty() && PackageItem.isPackage(stack)) {
                if (PackageItem.matchAddress(stack, targetAddress)) {
                    packagesInBox++;
                }
            }
        }

        if (packagesInBox == 0)
            return false;

        long alreadyClaimed = activeDeliveries.values().stream()
                .filter(t -> t.state == DeliveryState.PICKING_UP)
                .filter(t -> t.specificPackageId == null)
                .filter(t -> t.sourceMailbox.equals(sourcePos))
                .filter(t -> t.targetAddress.equals(targetAddress))
                .filter(t -> {
                    CourierHatEntry entry = hats.get(t.hatId);
                    return entry != null && entry.wearerUuid != null && t.id.equals(entry.currentTaskId);
                })
                .count();

        return packagesInBox > alreadyClaimed;
    }

    public void tryScheduleDeliveryFrom(Level level, GlobalPos sourcePos, String targetAddress) {
        MinecraftServer server = level.getServer();
        if (server == null)
            return;

        Iterator<Map.Entry<UUID, CourierHatEntry>> it = hats.entrySet().iterator();
        while (it.hasNext()) {
            CourierHatEntry entry = it.next().getValue();
            if (entry.wearerUuid == null)
                continue;

            Entity entity = findEntityByUuid(server, entry.wearerUuid);
            if (entity == null) {
                if (entry.wearerTypeId == null || "minecraft:player".equals(entry.wearerTypeId))
                    continue;

                if (entry.lastKnownPos != null) {
                    ServerLevel lvl = server.getLevel(entry.lastKnownPos.dimension());
                    if (lvl != null && lvl.isLoaded(entry.lastKnownPos.pos())) {
                        if (entry.currentTaskId != null) {
                            activeDeliveries.remove(entry.currentTaskId);
                        }
                        it.remove();
                        CreateCouriers.COURIERS.markDirty();
                    }
                }
            }
        }

        if (!hasUnclaimedPackage(server, sourcePos, targetAddress))
            return;

        GlobalPos targetMailboxPos = null;
        UUID targetPlayerId = null;

        if (targetAddress.startsWith("@")) {
            String playerName = targetAddress.substring(1);
            ServerPlayer targetPlayer = server.getPlayerList().getPlayerByName(playerName);
            if (targetPlayer != null && registeredPlayers.contains(targetPlayer.getUUID())) {
                targetPlayerId = targetPlayer.getUUID();
            }
        } else {
            targetMailboxPos = findMailboxByAddress(server, sourcePos, targetAddress);
        }

        if (targetMailboxPos == null && targetPlayerId == null)
            return;

        CourierHatEntry bestCourier = findAvailableCourier(server, sourcePos);
        if (bestCourier == null)
            return;

        Entity courierEntity = findEntityByUuid(server, bestCourier.wearerUuid);
        double speed = (courierEntity instanceof LivingEntity living && living.getAttribute(Attributes.MOVEMENT_SPEED) != null)
                ? living.getAttributeValue(Attributes.MOVEMENT_SPEED)
                : 0.25;

        DeliveryTask task = (targetPlayerId != null)
                ? DeliveryTask.toPlayer(bestCourier.hatId, sourcePos, targetPlayerId, targetAddress, speed)
                : DeliveryTask.toMailbox(bestCourier.hatId, sourcePos, targetMailboxPos, targetAddress, speed);

        activeDeliveries.put(task.id, task);
        bestCourier.currentTaskId = task.id;
        CreateCouriers.COURIERS.markDirty();
    }
}