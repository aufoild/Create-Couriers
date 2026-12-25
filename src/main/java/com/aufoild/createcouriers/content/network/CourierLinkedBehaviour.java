package com.aufoild.createcouriers.content.network;

import com.aufoild.createcouriers.CPDataComponents;
import com.aufoild.createcouriers.CreateCouriers;
import com.google.common.cache.Cache;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.foundation.utility.TickBasedCache;
import net.minecraft.ChatFormatting;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;


import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

public class CourierLinkedBehaviour extends BlockEntityBehaviour {
    public static final BehaviourType<CourierLinkedBehaviour> TYPE = new BehaviourType<>();

    public static final AtomicInteger LINK_ID_GENERATOR = new AtomicInteger();
    public int linkId; // Runtime context, not saved to disk

    private final NodeType nodeType;
    public UUID networkId;
    @Nullable public UUID placedBy;

    private boolean addedGlobally = false;
    private boolean loadedGlobally = false;

    private static final Cache<UUID, Cache<Integer, WeakReference<CourierLinkedBehaviour>>> LINKS =
            new TickBasedCache<>(20, true);

    private static final Cache<UUID, Cache<Integer, WeakReference<CourierLinkedBehaviour>>> CLIENT_LINKS =
            new TickBasedCache<>(20, true, true);

    public CourierLinkedBehaviour(SmartBlockEntity be, NodeType nodeType) {
        super(be);
        networkId = UUID.randomUUID();
        linkId = LINK_ID_GENERATOR.getAndIncrement();
        this.nodeType = nodeType;
    }

    public static Collection<CourierLinkedBehaviour> getAllPresent(UUID freq, boolean sortByPriority) {
        return getAllPresent(freq, sortByPriority, false);
    }

    public static Collection<CourierLinkedBehaviour> getAllPresent(UUID freq, boolean sortByPriority,
                                                                        boolean clientSide) {
        Cache<Integer, WeakReference<CourierLinkedBehaviour>> cache =
                (clientSide ? CLIENT_LINKS : LINKS).getIfPresent(freq);
        if (cache == null)
            return Collections.emptyList();
        Stream<CourierLinkedBehaviour> stream = new LinkedList<>(cache.asMap()
                .values()).stream()
                .map(WeakReference::get)
                .filter(CourierLinkedBehaviour::isValidLink);

        return stream.toList();
    }

    public static void keepAlive(CourierLinkedBehaviour behaviour) {
        boolean onClient = behaviour.blockEntity.getLevel().isClientSide;
        try {
            Cache<Integer, WeakReference<CourierLinkedBehaviour>> cache =
                    (onClient ? CLIENT_LINKS : LINKS).get(behaviour.networkId, () -> new TickBasedCache<>(400, false));

            if (cache == null)
                return;

            WeakReference<CourierLinkedBehaviour> reference =
                    cache.get(behaviour.linkId, () -> new WeakReference<>(behaviour));
            cache.put(behaviour.linkId, reference.get() != behaviour ? new WeakReference<>(behaviour) : reference);

        } catch (ExecutionException e) {
            e.printStackTrace();
        }
    }

    public static void remove(CourierLinkedBehaviour behaviour) {
        Cache<Integer, WeakReference<CourierLinkedBehaviour>> cache = LINKS.getIfPresent(behaviour.networkId);
        if (cache != null)
            cache.invalidate(behaviour.linkId);
    }

    @Override
    public void unload() {
//        if (loadedGlobally && global && getWorld() != null)
//            CreateCouriers.COURIERS.linkInvalidated(networkId, getGlobalPos());
        super.unload();
        remove(this);
    }

    @Override
    public void lazyTick() {
        keepAlive(this);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (getWorld().isClientSide)
            return;

        if (!loadedGlobally) {
            loadedGlobally = true;
            CreateCouriers.COURIERS.linkLoaded(networkId, getGlobalPos(), nodeType);
            // Call keepAlive regardless of redstone power.
            // Otherwise, when no redstone power is present
            // keepAlive won't be called until next lazy tick.
            keepAlive(this);
        }

        if (!addedGlobally) {
            addedGlobally = true;
            blockEntity.setChanged();
            CreateCouriers.COURIERS.linkAdded(networkId, getGlobalPos(), placedBy, nodeType);
        }
    }

    public GlobalPos getGlobalPos() {
        return GlobalPos.of(getWorld().dimension(), getPos());
    }

    @Override
    public void destroy() {
        super.destroy();
        if (!getWorld().isClientSide() && addedGlobally && networkId != null) {
            CreateCouriers.COURIERS.linkRemoved(networkId, getGlobalPos());
            addedGlobally = false;
        }
    }

    public boolean mayInteract(Player player) {
        return CreateCouriers.COURIERS.mayInteract(networkId, player);
    }

    public boolean mayAdministrate(Player player) {
        return CreateCouriers.COURIERS.mayAdministrate(networkId, player);
    }

    public static boolean isValidLink(CourierLinkedBehaviour link) {
        return link != null && !link.blockEntity.isRemoved() && !link.blockEntity.isChunkUnloaded();
    }

    @Override
    public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(nbt, registries, clientPacket);
        if (networkId != null)
            nbt.putUUID("NetworkId", networkId);
        if (placedBy != null)
            nbt.putUUID("PlacedBy", placedBy);
        nbt.putBoolean("Added", addedGlobally);
    }

    @Override
    public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(nbt, registries, clientPacket);
        if (nbt.contains("NetworkId"))
            networkId = nbt.getUUID("NetworkId");
        if (nbt.contains("PlacedBy"))
            placedBy = nbt.getUUID("PlacedBy");
        addedGlobally = nbt.getBoolean("Added");
    }

    public boolean mayInteractMessage(Player player) {
        boolean mayInteract = CreateCouriers.COURIERS.mayInteract(networkId, player);
        if (!mayInteract)
            player.displayClientMessage(CreateLang.translate("logistically_linked.protected")
                    .style(ChatFormatting.RED)
                    .component(), true);
        return mayInteract;
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}
