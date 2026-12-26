package com.aufoild.createcouriers.content.network;

import com.aufoild.createcouriers.content.items.сourierhat.CourierHatItem;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.UUID;

public class CourierHatEntry {
    public UUID hatId;
    public HatStatus status = HatStatus.IDLE;

    @Nullable public UUID wearerUuid;
    public String wearerTypeId = "";
    @Nullable public String customNameJson;
    @Nullable public GlobalPos lastKnownPos;
    @Nullable public UUID currentTaskId;

    public CourierHatEntry(UUID hatId) {
        this.hatId = hatId;
    }

    public void onNetworkRemoved(MinecraftServer server, CouriersNetwork network) {
//        this.status = HatStatus.IDLE;
//        this.currentTaskId = null;
//
//        if (wearerUuid != null && lastKnownPos != null) {
//            ServerLevel level = server.getLevel(lastKnownPos.dimension());
//            if (level != null) {
//                Entity entity = level.getEntity(wearerUuid);
//                if (entity instanceof LivingEntity living) {
//                    ItemStack headStack = living.getItemBySlot(EquipmentSlot.HEAD);
//                    if (headStack.getItem() instanceof CourierHatItem) {
//                        CourierHatItem.clearBindingData(headStack);
//                    }
//                }
//            }
//        }

        this.status = HatStatus.IDLE;
        this.currentTaskId = null;

        if (wearerUuid != null) {
            Entity entity = server.getPlayerList().getPlayer(wearerUuid);
            if (entity == null) {
                for (ServerLevel level : server.getAllLevels()) {
                    entity = level.getEntity(wearerUuid);
                    if (entity != null) break;
                }
            }

            if (entity instanceof LivingEntity living) {
                ItemStack headStack = living.getItemBySlot(EquipmentSlot.HEAD);
                if (headStack.getItem() instanceof CourierHatItem) {
                    CourierHatItem.clearBindingData(headStack);
                    living.setItemSlot(EquipmentSlot.HEAD, headStack);
                }
            }
        }
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("HatId", hatId);
        NBTHelper.writeEnum(tag, "Status", status);
        if (wearerUuid != null) tag.putUUID("WearerUuid", wearerUuid);
        if (customNameJson != null) tag.putString("WearerName", customNameJson);
        tag.putString("WearerType", wearerTypeId);
        if (currentTaskId != null) tag.putUUID("TaskId", currentTaskId);
        if (lastKnownPos != null) {
            tag.put("LastPos", NbtUtils.writeBlockPos(lastKnownPos.pos()));
            if (lastKnownPos.dimension() != Level.OVERWORLD)
                NBTHelper.writeResourceLocation(tag, "LastDim", lastKnownPos.dimension().location());
        }
        return tag;
    }

    public static CourierHatEntry read(CompoundTag tag) {
        CourierHatEntry entry = new CourierHatEntry(tag.getUUID("HatId"));
        entry.status = NBTHelper.readEnum(tag, "Status", HatStatus.class);

        if (tag.contains("WearerUuid")) entry.wearerUuid = tag.getUUID("WearerUuid");

        entry.customNameJson = tag.getString("WearerName");
        entry.wearerTypeId = tag.getString("WearerType");

        if (tag.contains("TaskId")) entry.currentTaskId = tag.getUUID("TaskId");

        NbtUtils.readBlockPos(tag, "LastPos").ifPresent(pos -> {
            ResourceKey<Level> dim = tag.contains("LastDim")
                    ? ResourceKey.create(Registries.DIMENSION, NBTHelper.readResourceLocation(tag, "LastDim"))
                    : Level.OVERWORLD;
            entry.lastKnownPos = GlobalPos.of(dim, pos);
        });

        return entry;
    }

    public Component getDisplayName(HolderLookup.Provider registries) {
        if (customNameJson != null && !customNameJson.isEmpty()) {
            Component custom = Component.Serializer.fromJson(customNameJson, registries);
            if (custom != null) return custom;
        }
        if (!wearerTypeId.isEmpty()) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(wearerTypeId));
            return type.getDescription();
        }
        return Component.translatable("gui.createcouriers.unknown_courier");
    }
}
