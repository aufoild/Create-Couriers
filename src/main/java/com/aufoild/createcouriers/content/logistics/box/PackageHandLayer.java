package com.aufoild.createcouriers.content.logistics.box;

import com.aufoild.createcouriers.content.equipment.hats.CreateCourierHatArmorLayer;
import com.aufoild.createcouriers.content.equipment.сourierhat.CourierHatItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.trains.schedule.hat.TrainHatInfo;
import com.simibubi.create.content.trains.schedule.hat.TrainHatInfoReloadListener;
import com.simibubi.create.foundation.mixin.accessor.EntityRenderDispatcherAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class PackageHandLayer <T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    public PackageHandLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack ms, MultiBufferSource buffer, int light, LivingEntity entity,
                       float limbSwing, float limbSwingAmount, float partialTicks,
                       float ageInTicks, float netHeadYaw, float headPitch) {

        ItemStack heldStack = entity.getMainHandItem();
        if (heldStack.isEmpty() || !PackageItem.isPackage(heldStack))
            return;

        if (!(entity.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof CourierHatItem))
            return;

        M entityModel = getParentModel();

        ms.pushPose();

        TrainHatInfo info = TrainHatInfoReloadListener.getHatInfoFor(entity);
        List<ModelPart> partsToHead = new ArrayList<>();

        if (entityModel instanceof AgeableListModel<?> model) {
            if (model.young) {
                if (model.scaleHead) {
                    float f = 1.5F / model.babyHeadScale;
                    ms.scale(f, f, f);
                }
                ms.translate(0.0D, model.babyYHeadOffset / 16.0F, model.babyZHeadOffset / 16.0F);
            }

            ModelPart head = CreateCourierHatArmorLayer.getHeadPart(model);
            if (head != null) {
                partsToHead.add(head);
            }
        } else if (entityModel instanceof HierarchicalModel<?> model) {
            partsToHead.addAll(TrainHatInfo.getAdjustedPart(info, model.root(), "head"));
        }

        if (!partsToHead.isEmpty()) {
            partsToHead.forEach(part -> part.translateAndRotate(ms));

            ModelPart lastChild = partsToHead.get(partsToHead.size() - 1);
            if (!lastChild.isEmpty()) {
                ModelPart.Cube cube = lastChild.cubes.get(Mth.clamp(info.cubeIndex(), 0, lastChild.cubes.size() - 1));
                ms.translate(
                        info.offset().x() / 16.0F,
                        (cube.minY - cube.maxY + info.offset().y()) / 16.0F - 0.35F,
                        info.offset().z() / 16.0F
                );
                float max = Math.max(cube.maxX - cube.minX, cube.maxZ - cube.minZ) / 8.0F * info.scale();
                ms.scale(max, max, max);
            }

            ms.mulPose(Axis.YP.rotationDegrees(180.0F));
            ms.scale(0.65F, -0.65F, -0.65F);

            ItemInHandRenderer itemRenderer = Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer();
            itemRenderer.renderItem(
                    entity,
                    heldStack,
                    ItemDisplayContext.HEAD,
                    false,
                    ms,
                    buffer,
                    light
            );
        }

        ms.popPose();
    }

    public static void registerOnAll(EntityRenderDispatcher renderManager) {
        for (EntityRenderer<? extends Player> renderer : renderManager.getSkinMap().values())
            registerOn(renderer);
        for (EntityRenderer<?> renderer : ((EntityRenderDispatcherAccessor) renderManager).create$getRenderers().values())
            registerOn(renderer);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void registerOn(EntityRenderer<?> entityRenderer) {
        if (!(entityRenderer instanceof LivingEntityRenderer<?, ?> livingRenderer))
            return;

        boolean hasHandLayer = livingRenderer.layers.stream()
                .anyMatch(layer -> layer instanceof ItemInHandLayer<?, ?> || layer instanceof CrossedArmsItemLayer<?, ?>);
        if (hasHandLayer)
            return;

        EntityModel<?> model = livingRenderer.getModel();

        if (!(model instanceof HierarchicalModel) && !(model instanceof AgeableListModel) && !(model instanceof HumanoidModel))
            return;

        PackageHandLayer<?, ?> layer = new PackageHandLayer<>(livingRenderer);
        livingRenderer.addLayer((PackageHandLayer) layer);
    }

}
