package com.aufoild.createcouriers.content.equipment.сourierhat;

import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.entity.CourierDeliveryGoal;
import com.aufoild.createcouriers.content.network.*;
import com.aufoild.createcouriers.foundation.utility.CreateCouriersLang;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class CourierHatItem extends Item implements Equipable {
    public CourierHatItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isConnected(stack);
    }

    public boolean isConnected(ItemStack stack) {
        return getNetworkId(stack) != null;
    }

    @Nullable
    public static UUID getNetworkId(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.hasUUID("NetworkId") ? tag.getUUID("NetworkId") : null;
    }

    @Nullable
    public static UUID getHatId(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.hasUUID("HatId") ? tag.getUUID("HatId") : null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();

        if (player == null)
            return InteractionResult.FAIL;

        CourierLinkedBehaviour link = BlockEntityBehaviour.get(level, pos, CourierLinkedBehaviour.TYPE);
        if (link != null && link.networkId != null) {
            if (level.isClientSide)
                return InteractionResult.SUCCESS;
            if (!link.mayInteractMessage(player))
                return InteractionResult.SUCCESS;

            unregisterHat(stack);

            UUID newHatId = UUID.randomUUID();
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            tag.putUUID("NetworkId", link.networkId);
            tag.putUUID("HatId", newHatId);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

            CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(link.networkId);
            if (network != null) {
                network.hats.put(newHatId, new CourierHatEntry(newHatId));
                CreateCouriers.COURIERS.markDirty();
            }

            player.displayClientMessage(CreateCouriersLang.translateDirect("couriers_linked.tuned"), true);
            return InteractionResult.SUCCESS;
        }

        return super.useOn(context);
    }

    public static CourierHatEntry ensureRegistered(ItemStack stack, LivingEntity wearer) {
        UUID netId = getNetworkId(stack);
        if (netId == null)
            return null;

        CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
        if (network == null) {
            clearBindingData(stack);
            return null;
        }

        UUID hatId = getHatId(stack);
        CourierHatEntry existing = (hatId != null) ? network.hats.get(hatId) : null;

        if (existing == null || (existing.wearerUuid != null && !existing.wearerUuid.equals(wearer.getUUID()))) {
            UUID newHatId = UUID.randomUUID();
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            tag.putUUID("HatId", newHatId);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

            existing = new CourierHatEntry(newHatId);
            network.hats.put(newHatId, existing);
        }

        existing.wearerUuid = wearer.getUUID();
        existing.wearerTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(wearer.getType()).toString();
        existing.lastKnownPos = GlobalPos.of(wearer.level().dimension(), wearer.blockPosition());

        if (wearer instanceof PathfinderMob mob) {
            boolean hasGoal = mob.goalSelector.getAvailableGoals().stream()
                    .anyMatch(wrapped -> wrapped.getGoal() instanceof CourierDeliveryGoal);
            if (!hasGoal) {
                mob.goalSelector.addGoal(0, CourierDeliveryGoal.createFor(mob));
            }
        }

        CreateCouriers.COURIERS.markDirty();
        return existing;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown() && getNetworkId(stack) != null) {
            if (!level.isClientSide) {
                unregisterHat(stack);
                clearBindingData(stack);
                player.displayClientMessage(CreateCouriersLang.translateDirect("couriers_linked.cleared"), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        return swapWithEquipmentSlot(this, level, player, hand);
    }

    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND)
            return;

        Player player = event.getEntity();
        if (!(event.getTarget() instanceof Mob mob))
            return;

        if (mob.getType().is(Tags.EntityTypes.BOSSES))
            return;

        Level level = event.getLevel();
        ItemStack heldStack = player.getMainHandItem();
        ItemStack headStack = mob.getItemBySlot(EquipmentSlot.HEAD);

        if (heldStack.getItem() instanceof CourierHatItem && headStack.isEmpty()) {
            if (!level.isClientSide()) {
                ItemStack hatCopy = heldStack.copyWithCount(1);
                mob.setItemSlot(EquipmentSlot.HEAD, hatCopy);
                mob.setDropChance(EquipmentSlot.HEAD, 1.0f);
                mob.setPersistenceRequired();

                if (!player.getAbilities().instabuild) {
                    heldStack.shrink(1);
                }
                level.playSound(null, mob.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.0f, 1.0f);
            }

            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
            return;
        }

        if (heldStack.isEmpty() && headStack.getItem() instanceof CourierHatItem) {
            if (!level.isClientSide()) {
                mob.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                mob.setDropChance(EquipmentSlot.HEAD, 0.085f);
                player.setItemInHand(InteractionHand.MAIN_HAND, headStack);
                level.playSound(null, mob.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.0f, 0.9f);
            }

            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        }
    }

    public static void unregisterHat(ItemStack stack) {
        UUID netId = getNetworkId(stack);
        UUID hatId = getHatId(stack);
        if (netId == null || hatId == null)
            return;

        CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
        if (network != null) {
            CourierHatEntry entry = network.hats.get(hatId);
            if (entry != null && entry.wearerUuid == null) {
                network.hats.remove(hatId);
                CreateCouriers.COURIERS.markDirty();
            }
        }
    }

    public static void clearBindingData(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.remove("NetworkId");
        tag.remove("HatId");
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext tooltipContext,
                                @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, tooltipContext, tooltipComponents, tooltipFlag);

        if (getNetworkId(stack) == null)
            return;

        CreateCouriersLang.translate("couriers_linked.tooltip")
                .style(ChatFormatting.GOLD)
                .addTo(tooltipComponents);

        CreateCouriersLang.translate("couriers_linked.tooltip_clear")
                .style(ChatFormatting.GRAY)
                .addTo(tooltipComponents);
    }

    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity().level().isClientSide())
            return;

        for (net.minecraft.world.inventory.Slot slot : event.getContainer().slots) {
            ItemStack stack = slot.getItem();
            if (stack.getItem() instanceof CourierHatItem) {
                UUID netId = CourierHatItem.getNetworkId(stack);
                if (netId != null && !CreateCouriers.COURIERS.couriersNetworks.containsKey(netId)) {
                    CourierHatItem.clearBindingData(stack);
                    slot.setChanged();
                }
            }
        }
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide())
            return;

        if (event.getEntity() instanceof LivingEntity living) {
            ItemStack head = living.getItemBySlot(EquipmentSlot.HEAD);
            if (head.getItem() instanceof CourierHatItem) {
                CourierHatEntry entry = ensureRegistered(head, living);
                if (entry == null) {
                    living.setItemSlot(EquipmentSlot.HEAD, head);
                }
            }
        }
    }

    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide())
            return;

        if (event.getEntity() instanceof ItemEntity itemEntity) {
            ItemStack stack = itemEntity.getItem();
            if (stack.getItem() instanceof CourierHatItem) {
                Entity.RemovalReason reason = itemEntity.getRemovalReason();
                if (reason == Entity.RemovalReason.KILLED || reason == Entity.RemovalReason.DISCARDED) {
                    CourierHatItem.unregisterHat(stack);
                }
            }
        }
    }

    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity().level().isClientSide())
            return;
        if (event.getSlot() != EquipmentSlot.HEAD)
            return;

        LivingEntity entity = event.getEntity();

        ItemStack from = event.getFrom();
        if (from.getItem() instanceof CourierHatItem) {
            boolean droppedBox = false;
            ItemStack mainHand = entity.getMainHandItem();
            if (!mainHand.isEmpty() && PackageItem.isPackage(mainHand)) {
                entity.spawnAtLocation(mainHand.copy());
                entity.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                droppedBox = true;
            }

            UUID netId = CourierHatItem.getNetworkId(from);
            UUID hatId = CourierHatItem.getHatId(from);
            if (netId != null && hatId != null) {
                CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
                if (network != null && network.hats.containsKey(hatId)) {
                    CourierHatEntry entry = network.hats.get(hatId);
                    if (entity.getUUID().equals(entry.wearerUuid)) {
                        entry.wearerUuid = null;

                        if (entry.currentTaskId != null) {
                            DeliveryTask task = network.activeDeliveries.get(entry.currentTaskId);
                            if (task != null && droppedBox) {
                                task.droppedPos = GlobalPos.of(entity.level().dimension(), entity.blockPosition());
                                task.state = DeliveryState.PICKING_UP;
                            }
                        }

                        CreateCouriers.COURIERS.markDirty();
                    }
                } else {
                    clearBindingData(from);
                }
            }
        }


        ItemStack to = event.getTo();
        if (to.getItem() instanceof CourierHatItem) {
            CourierHatEntry entry = CourierHatItem.ensureRegistered(to, entity);
            if (entry == null) {
                entity.setItemSlot(EquipmentSlot.HEAD, to);
            }
        }
    }

    public static void onEnderTeleport(EntityTeleportEvent.EnderEntity event) {
        if (event.getEntity().level().isClientSide())
            return;

        if (event.getEntity() instanceof LivingEntity living) {
            ItemStack head = living.getItemBySlot(EquipmentSlot.HEAD);
            if (head.getItem() instanceof CourierHatItem && getNetworkId(head) != null) {
                event.setCanceled(true);
            }
        }
    }
//
//    public static void onLivingDeath(LivingDeathEvent event) {
//        LivingEntity entity = event.getEntity();
//        if (entity.level().isClientSide() || entity instanceof Player)
//            return;
//
//        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
//        if (head.getItem() instanceof CourierHatItem) {
//            UUID netId = getNetworkId(head);
//            UUID hatId = getHatId(head);
//            if (netId != null && hatId != null) {
//                CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
//                if (network != null && network.hats.containsKey(hatId)) {
//                    CourierHatEntry entry = network.hats.get(hatId);
//                    if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD) || event.getSource().is(DamageTypes.LAVA)) {
//                        entry.onNetworkRemoved(entity.getServer(), network);
//                    } else {
//                        entry.wearerUuid = null;
//                    }
//                    CreateCouriers.COURIERS.markDirty();
//                }
//            }
//        }
//    }
//
//    public static void onMobGriefing(EntityMobGriefingEvent event) {
//        if (event.getEntity() instanceof LivingEntity living) {
//            ItemStack head = living.getItemBySlot(EquipmentSlot.HEAD);
//            if (head.getItem() instanceof CourierHatItem && getNetworkId(head) != null) {
//                event.setCanGrief(false);
//            }
//        }
//    }
}
