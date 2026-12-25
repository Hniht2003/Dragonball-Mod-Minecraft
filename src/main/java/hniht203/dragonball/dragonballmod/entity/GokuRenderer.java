package hniht203.dragonball.dragonballmod.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Vẽ Goku bằng model + hoạt ảnh GeckoLib (thay cho HumanoidModel cũ). */
public class GokuRenderer extends GeoEntityRenderer<GokuEntity> {
    public GokuRenderer(EntityRendererProvider.Context context) {
        super(context, new GokuGeoModel());
        this.shadowRadius = 0.5F;
    }
}
