package com.aufoild.createcouriers.content.logistics.packagerLink;

import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GlobalCouriersManager {
    public Map<UUID, CouriersNetwork> couriersNetworks;

    private CouriersNetworkSavedData savedData;

    public GlobalCouriersManager() {
        couriersNetworks = new HashMap<>();
    }

//    public void levelLoaded(LevelAccessor level) {
//        MinecraftServer server = level.getServer();
//        if (server == null || server.overworld() != level)
//            return;
//        couriersNetworks = new HashMap<>();
//        savedData = null;
//        loadCouriersData(server);
//    }
//
//    public boolean mayInteract(UUID networkId, Player player) {
//        CouriersNetwork network = couriersNetworks.get(networkId);
//        return network == null || network.owner == null || !network.locked || network.owner.equals(player.getUUID());
//    }
//
//    public boolean mayAdministrate(UUID networkId, Player player) {
//        CouriersNetwork network = couriersNetworks.get(networkId);
//        return network == null || network.owner == null || network.owner.equals(player.getUUID());
//    }
//
//    public boolean isLockable(UUID networkId) {
//        CouriersNetwork network = couriersNetworks.get(networkId);
//        return network != null;
//    }
//
//    public boolean isLocked(UUID networkId) {
//        CouriersNetwork network = couriersNetworks.get(networkId);
//        return network != null && network.locked;
//    }
//
//    public void linkAdded(UUID networkId, GlobalPos pos, UUID ownedBy) {
//        CouriersNetwork network = couriersNetworks.computeIfAbsent(networkId, $ -> new CouriersNetwork(networkId));
//        network.totalLinks.add(pos);
//        if (ownedBy != null && network.owner == null)
//            network.owner = ownedBy;
//        markDirty();
//    }
//
//    public void linkLoaded(UUID networkId, GlobalPos pos) {
//        couriersNetworks.computeIfAbsent(networkId, $ -> new CouriersNetwork(networkId)).loadedLinks.add(pos);
//    }
//
//    public void linkRemoved(UUID networkId, GlobalPos pos) {
//        CouriersNetwork courierNetwork = couriersNetworks.get(networkId);
//        if (courierNetwork == null)
//            return;
//        courierNetwork.totalLinks.remove(pos);
//        courierNetwork.loadedLinks.remove(pos);
//        if (courierNetwork.totalLinks.size() <= 0)
//            couriersNetworks.remove(networkId);
//        markDirty();
//    }
//
//    public void linkInvalidated(UUID networkId, GlobalPos pos) {
//        CouriersNetwork courierNetwork = couriersNetworks.get(networkId);
//        if (courierNetwork == null)
//            return;
//        courierNetwork.loadedLinks.remove(pos);
//    }
//
//    public int getUnloadedLinkCount(UUID networkId) {
//        CouriersNetwork courierNetwork = couriersNetworks.get(networkId);
//        if (courierNetwork == null)
//            return 0;
//        return courierNetwork.totalLinks.size() - courierNetwork.loadedLinks.size();
//    }
//
//    @Nullable
//    public RequestPromiseQueue getQueuedPromises(UUID networkId) {
//        return !couriersNetworks.containsKey(networkId) ? null : couriersNetworks.get(networkId).panelPromises;
//    }
//
//    public boolean hasQueuedPromises(UUID networkId) {
//        return couriersNetworks.containsKey(networkId) && !couriersNetworks.get(networkId).panelPromises.isEmpty();
//    }
//
//    private void loadCouriersData(MinecraftServer server) {
//        if (savedData != null)
//            return;
//        savedData = CouriersNetworkSavedData.load(server);
//        couriersNetworks = savedData.getCouriersNetworks();
//    }
//
//    public void tick(Level level) {
//        if (level.dimension() != Level.OVERWORLD)
//            return;
//        couriersNetworks.forEach((id, network) -> {
//            network.panelPromises.tick();
//        });
//    }
//
//    public void markDirty() {
//        if (savedData != null)
//            savedData.setDirty();
//    }
}
