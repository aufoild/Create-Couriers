package com.aufoild.createcouriers.content.logistics.packagerLink;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

public class CouriersNetwork {
    public UUID id;

    public UUID owner;
    public boolean locked;

    public CouriersNetwork(UUID networkId) {
        id = networkId;
        owner = null;
        locked = false;
    }

    public CompoundTag write(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);

        if (owner != null)
            tag.putUUID("Owner", owner);

        tag.putBoolean("Locked", locked);
        return tag;
    }

    public static CouriersNetwork read(CompoundTag compoundTag, HolderLookup.Provider provider) {
        CouriersNetwork network = new CouriersNetwork(compoundTag.getUUID("Id"));

        network.owner = compoundTag.contains("Owner") ? compoundTag.getUUID("Owner") : null;
        network.locked = compoundTag.getBoolean("Locked");

        return network;
    }
}
