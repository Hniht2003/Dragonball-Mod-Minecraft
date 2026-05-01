package hniht203.dragonball.dragonballmod.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GokuRenderer extends MobRenderer<GokuEntity, HumanoidModel<GokuEntity>> {

    private static final ResourceLocation GOKU_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/goku.png");
    private static final ResourceLocation SSJ_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/ssj1.png");
    private static final ResourceLocation SSJ2_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/ssj2.png");
    private static final ResourceLocation SSJ3_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/ssj3.png");
    private static final ResourceLocation SSJ4_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/ssj4.png");
    private static final ResourceLocation SSJG_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/ssjg.png");
    private static final ResourceLocation SSJB_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/ssjb.png");
    private static final ResourceLocation UI_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/ui.png");
    private static final ResourceLocation MUI_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/mui.png");

    public GokuRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(GokuEntity entity) {
        int form = entity.getEntityData().get(GokuEntity.FORM_LEVEL);

        if (form == 9) {
            return MUI_TEXTURE;
        } else if (form == 8) {
            return UI_TEXTURE;
        } else if (form == 7) {
            return SSJB_TEXTURE;
        } else if (form == 6) {
            return SSJG_TEXTURE;
        } else if (form == 5) {
            return SSJ4_TEXTURE;
        } else if (form == 4) {
            return SSJ3_TEXTURE;
        } else if (form == 3) {
            return SSJ2_TEXTURE;
        } else if (form == 2) {
            return SSJ_TEXTURE;
        }

        return GOKU_TEXTURE;
    }

    @Override
    protected void scale(GokuEntity entity, PoseStack poseStack, float partialTickTime) {
        // [ĐÃ SỬA] Đưa kích thước về chuẩn người chơi (1.0f) để không bị lỗi ẩn tóc / outer layer
        float scaleFactor = 1.0f;
        poseStack.scale(scaleFactor, scaleFactor, scaleFactor);
    }
}