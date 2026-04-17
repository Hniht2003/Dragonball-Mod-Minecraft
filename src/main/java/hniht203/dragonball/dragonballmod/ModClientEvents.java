package hniht203.dragonball.dragonballmod;

import hniht203.dragonball.dragonballmod.entity.GokuRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Dragonballmod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModClientEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Dragonballmod.GOKU.get(), GokuRenderer::new);
        // Dùng bộ render mặc định ném Item của game để vẽ quả đạn
        event.registerEntityRenderer(Dragonballmod.KI_BLAST.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(Dragonballmod.KAMEHAMEHA_ENTITY.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(Dragonballmod.GENKI_DAMA.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);



    }

}