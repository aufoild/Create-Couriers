package com.aufoild.createcouriers.content.network.delivery;

import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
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

    public Vec3 virtualPos;
    public double mobSpeed;

    private DeliveryTask(UUID id, UUID hatId, GlobalPos sourceMailbox, String targetAddress, Vec3 startPos, double mobSpeed) {
        this.id = id;
        this.hatId = hatId;
        this.sourceMailbox = sourceMailbox;
        this.targetAddress = targetAddress;
        this.state = DeliveryState.PICKING_UP;
        this.virtualPos = startPos;
        this.mobSpeed = mobSpeed;
    }

    public static DeliveryTask toMailbox(UUID hatId, GlobalPos sourceMailbox, GlobalPos targetMailbox, String targetAddress, Vec3 courierPos, double mobSpeed) {
        DeliveryTask task = new DeliveryTask(UUID.randomUUID(), hatId, sourceMailbox, targetAddress, courierPos, mobSpeed);
        task.targetMailbox = targetMailbox;
        return task;
    }

    public static DeliveryTask toPlayer(UUID hatId, GlobalPos sourceMailbox, UUID targetPlayer, String targetAddress, Vec3 courierPos, double mobSpeed) {
        DeliveryTask task = new DeliveryTask(UUID.randomUUID(), hatId, sourceMailbox, targetAddress, courierPos, mobSpeed);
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

        tag.putDouble("VX", virtualPos.x);
        tag.putDouble("VY", virtualPos.y);
        tag.putDouble("VZ", virtualPos.z);
        tag.putDouble("MobSpeed", mobSpeed);

        return tag;
    }

    public static DeliveryTask read(CompoundTag tag, HolderLookup.Provider registries) {
        UUID id = tag.getUUID("Id");
        UUID hatId = tag.getUUID("HatId");
        GlobalPos source = readGlobalPos(tag.getCompound("SourceMailbox"));
        String address = tag.getString("TargetAddress");
        Vec3 vPos = new Vec3(tag.getDouble("VX"), tag.getDouble("VY"), tag.getDouble("VZ"));
        double speed = tag.getDouble("MobSpeed");

        DeliveryTask task = new DeliveryTask(id, hatId, source, address, vPos, speed);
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

    public void tick(Level level) {

    }
}
