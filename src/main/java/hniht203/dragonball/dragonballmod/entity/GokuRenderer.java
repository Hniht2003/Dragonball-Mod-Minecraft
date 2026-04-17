package hniht203.dragonball.dragonballmod.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GokuRenderer extends MobRenderer<GokuEntity, HumanoidModel<GokuEntity>> {

    // Đường dẫn tới file skin goku.png bạn vừa bỏ vào
    private static final ResourceLocation GOKU_TEXTURE =
            new ResourceLocation("dragonballmod", "textures/entity/goku.png");

    public GokuRenderer(EntityRendererProvider.Context context) {
        // Dùng form người chuẩn (Humanoid)
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(GokuEntity entity) {
        // Trả về skin Goku thật thay vì Zombie
        return GOKU_TEXTURE;
    }

    // ĐÂY LÀ PHẦN CODE ĐỂ TĂNG CHIỀU CAO (SCALE)
    @Override
    protected void scale(GokuEntity entity, PoseStack poseStack, float partialTickTime) {
        // Model người bình thường cao ~1.8 block. Wither Skeleton cao 2.4 block.
        // Tỷ lệ scale cần thiết là: 2.4 / 1.8 = 1.3333f
        float scaleFactor = 1.3333f;

        // Phóng to theo cả 3 chiều X, Y, Z
        poseStack.scale(scaleFactor, scaleFactor, scaleFactor);
    }
}