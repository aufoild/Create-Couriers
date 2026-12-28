package com.aufoild.createcouriers.content.network;

import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.blocks.mailbox.MailboxBlockEntity;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class DeliveryTask {
    public UUID id;
    public UUID hatId;
    public DeliveryState state;

    public GlobalPos sourceMailbox;
    public String targetAddress;

    @Nullable public GlobalPos targetMailbox;
    @Nullable public UUID targetPlayer;
    @Nullable public UUID specificPackageId;
    @Nullable public GlobalPos droppedPos;

    public double mobSpeed;

    private DeliveryTask(UUID id, UUID hatId, GlobalPos sourceMailbox, String targetAddress, double mobSpeed) {
        this.id = id;
        this.hatId = hatId;
        this.sourceMailbox = sourceMailbox;
        this.targetAddress = targetAddress;
        this.state = DeliveryState.PICKING_UP;
        this.mobSpeed = mobSpeed;
    }

    public static DeliveryTask toMailbox(UUID hatId, GlobalPos sourceMailbox, GlobalPos targetMailbox, String targetAddress, double mobSpeed) {
        DeliveryTask task = new DeliveryTask(UUID.randomUUID(), hatId, sourceMailbox, targetAddress, mobSpeed);
        task.targetMailbox = targetMailbox;
        return task;
    }

    public static DeliveryTask toPlayer(UUID hatId, GlobalPos sourceMailbox, UUID targetPlayer, String targetAddress, double mobSpeed) {
        DeliveryTask task = new DeliveryTask(UUID.randomUUID(), hatId, sourceMailbox, targetAddress, mobSpeed);
        task.targetPlayer = targetPlayer;
        return task;
    }

    public CompoundTag write(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putUUID("HatId", hatId);
        NBTHelper.writeEnum(tag, "State", state);

        tag.put("SourceMailbox", writeGlobalPos(sourceMailbox));
        tag.putString("TargetAddress", targetAddress);

        if (targetMailbox != null)
            tag.put("TargetMailbox", writeGlobalPos(targetMailbox));
        if (targetPlayer != null)
            tag.putUUID("TargetPlayer", targetPlayer);
        if (specificPackageId != null)
            tag.putUUID("SpecificPackageId", specificPackageId);
        if (droppedPos != null)
            tag.put("DroppedPos", writeGlobalPos(droppedPos));

        tag.putDouble("MobSpeed", mobSpeed);

        return tag;
    }

    public static DeliveryTask read(CompoundTag tag, HolderLookup.Provider registries) {
        UUID id = tag.getUUID("Id");
        UUID hatId = tag.getUUID("HatId");
        GlobalPos source = readGlobalPos(tag.getCompound("SourceMailbox"));
        String address = tag.getString("TargetAddress");
        double speed = tag.getDouble("MobSpeed");

        DeliveryTask task = new DeliveryTask(id, hatId, source, address, speed);
        task.state = NBTHelper.readEnum(tag, "State", DeliveryState.class);

        if (tag.contains("TargetMailbox"))
            task.targetMailbox = readGlobalPos(tag.getCompound("TargetMailbox"));
        if (tag.contains("TargetPlayer"))
            task.targetPlayer = tag.getUUID("TargetPlayer");
        if (tag.contains("SpecificPackageId"))
            task.specificPackageId = tag.getUUID("SpecificPackageId");
        if (tag.contains("DroppedPos"))
            task.droppedPos = readGlobalPos(tag.getCompound("DroppedPos"));

        return task;
    }

    private static CompoundTag writeGlobalPos(GlobalPos p) {
        CompoundTag nbt = new CompoundTag();
        nbt.put("Pos", NbtUtils.writeBlockPos(p.pos()));
        if (p.dimension() != Level.OVERWORLD)
            NBTHelper.writeResourceLocation(nbt, "Dim", p.dimension().location());
        return nbt;
    }

    private static GlobalPos readGlobalPos(CompoundTag nbt) {
        return GlobalPos.of(nbt.contains("Dim")
                ? ResourceKey.create(Registries.DIMENSION, NBTHelper.readResourceLocation(nbt, "Dim"))
                : Level.OVERWORLD, NBTHelper.readBlockPos(nbt, "Pos"));
    }

    public boolean tick(Level level, CouriersNetwork network) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel))
            return false;

        MinecraftServer server = serverLevel.getServer();
        CourierHatEntry entry = network.hats.get(this.hatId);

        if (entry == null) {
            return true;
        }

        if (entry.wearerUuid != null && server.getPlayerList().getPlayer(entry.wearerUuid) != null) {
            return false;
        }

        return false;
    }

    @Nullable
    private static GlobalPos getPlayerGlobalPos(MinecraftServer server, @Nullable UUID playerId) {
        if (playerId == null) return null;
        ServerPlayer p = server.getPlayerList().getPlayer(playerId);
        return p != null ? GlobalPos.of(p.level().dimension(), p.blockPosition()) : null;
    }
}
