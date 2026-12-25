package com.aufoild.createcouriers.content.network;

import com.aufoild.createcouriers.CreateCouriers;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CouriersNetworkSavedData extends SavedData {
    private Map<UUID, CouriersNetwork> couriersNetworks = new HashMap<>();

    public static SavedData.Factory<CouriersNetworkSavedData> factory() {
        return new SavedData.Factory<>(CouriersNetworkSavedData::new, CouriersNetworkSavedData::load);
    }

    @Override
    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider registries) {
        GlobalCouriersManager couriers = CreateCouriers.COURIERS;
        nbt.put("CouriersNetworks",
                NBTHelper.writeCompoundList(couriers.couriersNetworks.values(), network -> network.write(registries)));
        return nbt;
    }

    private static CouriersNetworkSavedData load(CompoundTag nbt, HolderLookup.Provider registries) {
        CouriersNetworkSavedData sd = new CouriersNetworkSavedData();
        sd.couriersNetworks = new HashMap<>();
        NBTHelper.iterateCompoundList(nbt.getList("CouriersNetworks", Tag.TAG_COMPOUND), c -> {
            CouriersNetwork network = CouriersNetwork.read(c, registries);
            sd.couriersNetworks.put(network.id, network);
        });
        return sd;
    }

    public Map<UUID, CouriersNetwork> getCouriersNetworks() {
        return couriersNetworks;
    }

    private CouriersNetworkSavedData() {}

    public static CouriersNetworkSavedData load(MinecraftServer server) {
        return server.overworld()
                .getDataStorage()
                .computeIfAbsent(factory(), "create_couriers");
    }
}
