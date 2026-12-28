package com.aufoild.createcouriers.content.network;

import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.equipment.сourierhat.CourierHatItem;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GlobalCouriersManager {
    public Map<UUID, CouriersNetwork> couriersNetworks;

    private CouriersNetworkSavedData savedData;

    public GlobalCouriersManager() {
        couriersNetworks = new HashMap<>();
    }

    public void levelLoaded(LevelAccessor level) {
        MinecraftServer server = level.getServer();
        if (server == null || server.overworld() != level)
            return;
        couriersNetworks = new HashMap<>();
        savedData = null;
        loadLogisticsData(server);
    }

    public boolean mayInteract(UUID networkId, Player player) {
        CouriersNetwork network = couriersNetworks.get(networkId);
        return network == null || network.owner == null || !network.locked || network.owner.equals(player.getUUID());
    }

    public boolean mayAdministrate(UUID networkId, Player player) {
        CouriersNetwork network = couriersNetworks.get(networkId);
        return network == null || network.owner == null || network.owner.equals(player.getUUID());
    }

    public boolean isLockable(UUID networkId) {
        CouriersNetwork network = couriersNetworks.get(networkId);
        return network != null;
    }

    public boolean isLocked(UUID networkId) {
        CouriersNetwork network = couriersNetworks.get(networkId);
        return network != null && network.locked;
    }

    public void linkAdded(UUID networkId, GlobalPos pos, UUID ownedBy, NodeType type) {
        CouriersNetwork network = couriersNetworks.computeIfAbsent(networkId, $ -> new CouriersNetwork(networkId));
        CreateCouriers.LOGGER.atInfo().log("Link created, id " + networkId.toString());

        if (ownedBy != null && network.owner == null)
            network.owner = ownedBy;

        switch (type) {
            case MAILBOX -> network.mailboxes.put(pos, "");
            case TICKER -> network.tickers.add(pos);
            case REGISTRY -> network.addressRegistries.add(pos);
        }

        markDirty();
    }

    public void linkLoaded(UUID networkId, GlobalPos pos, NodeType type) {
        CreateCouriers.LOGGER.atInfo().log("Link loaded, id " + networkId.toString());

        switch (type) {
            case MAILBOX -> {
                couriersNetworks.computeIfAbsent(networkId, $ -> new CouriersNetwork(networkId)).mailboxes.put(pos, "");
            }
            case TICKER -> {
                couriersNetworks.computeIfAbsent(networkId, $ -> new CouriersNetwork(networkId)).tickers.add(pos);
            }
            case REGISTRY -> {
                couriersNetworks.computeIfAbsent(networkId, $ -> new CouriersNetwork(networkId)).addressRegistries.add(pos);
            }
        }
    }

//    public void linkInvalidated(UUID networkId, GlobalPos globalPos) {
//
//    }

    public void linkRemoved(UUID networkId, GlobalPos pos) {
        CouriersNetwork couriersNetwork = couriersNetworks.get(networkId);
        if (couriersNetwork == null)
            return;
        couriersNetwork.mailboxes.remove(pos);
        couriersNetwork.tickers.remove(pos);
        couriersNetwork.addressRegistries.remove(pos);
        CreateCouriers.LOGGER.atInfo().log("Link removed, left " + (couriersNetwork.mailboxes.size() + couriersNetwork.tickers.size() + couriersNetwork.addressRegistries.size()));

        if (couriersNetwork.mailboxes.isEmpty() && couriersNetwork.tickers.isEmpty() &&  couriersNetwork.addressRegistries.isEmpty()) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                for (CourierHatEntry entry : couriersNetwork.hats.values()) {
                    entry.onNetworkRemoved(server, couriersNetwork);
                }

                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                        ItemStack invStack = player.getInventory().getItem(i);
                        if (invStack.getItem() instanceof CourierHatItem && networkId.equals(CourierHatItem.getNetworkId(invStack))) {
                            CourierHatItem.clearBindingData(invStack);
                        }
                    }
                }

                for (ServerLevel serverLevel : server.getAllLevels()) {
                    for (Entity entity : serverLevel.getAllEntities()) {
                        if (entity instanceof ItemEntity itemEntity) {
                            ItemStack itemStack = itemEntity.getItem();
                            if (itemStack.getItem() instanceof CourierHatItem && networkId.equals(CourierHatItem.getNetworkId(itemStack))) {
                                ItemStack cleaned = itemStack.copy();
                                CourierHatItem.clearBindingData(cleaned);
                                itemEntity.setItem(cleaned);
                            }
                        }
                    }
                }
            }

            couriersNetwork.activeDeliveries.clear();
            couriersNetwork.hats.clear();
            CreateCouriers.LOGGER.atInfo().log("Link destroyed, id " + networkId.toString());
            couriersNetworks.remove(networkId);
        }
        markDirty();
    }

    private void loadLogisticsData(MinecraftServer server) {
        if (savedData != null)
            return;
        savedData = CouriersNetworkSavedData.load(server);
        couriersNetworks = savedData.getCouriersNetworks();
    }

    public void tick(Level level) {
        if (level.dimension() != Level.OVERWORLD)
            return;
        couriersNetworks.forEach((id, network) -> {
            network.tick(level);
        });
    }

    public void markDirty() {
        if (savedData != null)
            savedData.setDirty();
    }
}
