package com.aufoild.createcouriers.content.network;

import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.*;

public class CouriersNetwork {
    public UUID id;
    public UUID owner;
    public boolean locked;

    public Set<GlobalPos> mailboxes;
    public Set<GlobalPos> tickers;
    public Set<GlobalPos> addressRegistries;
    public Map<UUID, CourierHatEntry> hats;
    public Set<UUID> registeredPlayers;

    public Map<UUID, DeliveryTask> activeDeliveries;

    public CouriersNetwork(UUID networkId) {
        id = networkId;
        owner = null;
        locked = false;
        mailboxes = new HashSet<>();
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

        tag.put("Mailboxes", NBTHelper.writeCompoundList(mailboxes, p -> {
            CompoundTag nbt = new CompoundTag();
            nbt.put("Pos", NbtUtils.writeBlockPos(p.pos()));
            if (p.dimension() != Level.OVERWORLD)
                NBTHelper.writeResourceLocation(nbt, "Dim", p.dimension().location());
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
            network.mailboxes.add(GlobalPos.of(nbt.contains("Dim")
                    ? ResourceKey.create(Registries.DIMENSION, NBTHelper.readResourceLocation(nbt, "Dim"))
                    : Level.OVERWORLD, NBTHelper.readBlockPos(nbt, "Pos")));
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
        activeDeliveries.forEach((id, task) -> {
            task.tick(level);
        });
    }
}