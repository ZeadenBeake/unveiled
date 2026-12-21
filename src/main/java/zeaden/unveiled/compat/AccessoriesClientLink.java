package zeaden.unveiled.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
import zeaden.unveiled.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws head-worn gear on the head when it is worn in an Accessories slot. Load only when Accessories is present. */
final class AccessoriesClientLink {
    static void register() {
        AccessoriesRendererRegistry.registerRenderer(ModItems.HEADLAMP.get(), HeadRenderer::new);
        AccessoriesRendererRegistry.registerRenderer(ModItems.NIGHT_VISION.get(), HeadRenderer::new);
    }

    /**
     * Vanilla's head layer, reproduced: the model is drawn on the head with the "head" display transform, so the
     * headlamp looks the same in either slot.
     */
    private static final class HeadRenderer implements AccessoryRenderer {
        @Override
        public <M extends LivingEntity> void render(ItemStack stack, SlotReference reference, PoseStack matrices,
                                                    EntityModel<M> model, MultiBufferSource buffers, int light,
                                                    float limbSwing, float limbSwingAmount, float partialTicks,
                                                    float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(model instanceof HumanoidModel<?> humanoid)) {
                return;
            }
            matrices.pushPose();
            humanoid.head.translateAndRotate(matrices);
            matrices.translate(0.0f, -0.25f, 0.0f);
            matrices.mulPose(Axis.YP.rotationDegrees(180.0f));
            matrices.scale(0.625f, -0.625f, -0.625f);
            Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer()
                    .renderItem(reference.entity(), stack, ItemDisplayContext.HEAD, false, matrices, buffers, light);
            matrices.popPose();
        }
    }

    private AccessoriesClientLink() {
    }
}
