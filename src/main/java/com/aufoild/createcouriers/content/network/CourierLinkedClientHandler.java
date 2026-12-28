package com.aufoild.createcouriers.content.network;

import com.aufoild.createcouriers.content.equipment.сourierhat.CourierHatItem;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.UUID;

import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;

public class CourierLinkedClientHandler {
    private static UUID previouslyHeldFrequency;

    public static void tick() {
        previouslyHeldFrequency = null;

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null)
            return;

        ItemStack mainHandItem = player.getMainHandItem();
        UUID uuid = getNetworkIdFromStack(mainHandItem);
        if (uuid == null) {
            uuid = getNetworkIdFromStack(mainHandItem);
        }
        if (uuid == null)
            return;

        previouslyHeldFrequency = uuid;

        for (CourierLinkedBehaviour behaviour : CourierLinkedBehaviour.getAllPresent(uuid, false, true)) {
            SmartBlockEntity be = behaviour.blockEntity;
            VoxelShape shape = be.getBlockState()
                    .getShape(player.level(), be.getBlockPos());
            if (shape.isEmpty())
                continue;
            if (!player.canInteractWithBlock(be.getBlockPos(), 64))
                continue;
            for (int i = 0; i < shape.toAabbs()
                    .size(); i++) {
                AABB aabb = shape.toAabbs()
                        .get(i);
                Outliner.getInstance()
                        .showAABB(Pair.of(behaviour, i), aabb.inflate(-1 / 128f)
                                .move(be.getBlockPos()), 2)
                        .lineWidth(1 / 32f)
                        .disableLineNormals()
                        .colored(AnimationTickHolder.getTicks() % 16 < 8 ? 0x708DAD : 0x90ADCD);
            }

        }
    }


    @Nullable
    private static UUID getNetworkIdFromStack(ItemStack stack) {
        if (stack.isEmpty())
            return null;

        if (stack.getItem() instanceof CourierHatItem) {
            return CourierHatItem.getNetworkId(stack);
        }

        if (stack.getItem() instanceof CourierLinkedBlockItem && CourierLinkedBlockItem.isTuned(stack)) {
            CompoundTag tag = stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY).copyTag();
            return tag.hasUUID("NetworkId") ? tag.getUUID("NetworkId") : null;
        }

        return null;
    }
}
