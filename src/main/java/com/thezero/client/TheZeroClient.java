package com.thezero.client;

import com.thezero.TheZeroBoss;
import com.thezero.TheZeroMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.Music;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(value = TheZeroMod.ID, dist = Dist.CLIENT)
public class TheZeroClient {
    public TheZeroClient(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) ->
                e.registerLayerDefinition(ZeroModel.LAYER, ZeroModel::createLayer));
        modBus.addListener((RegisterEvent e) -> e.register(ClientRegistries.ENTITY_RENDERER, r -> {
            EntityRendererProvider<TheZeroBoss> provider = ZeroRenderer::new;
            r.register(BuiltInRegistries.ENTITY_TYPE.getKey(TheZeroMod.BOSS.get()), provider);
        }));
        NeoForge.EVENT_BUS.addListener(TheZeroClient::selectMusic);
    }

    /** Muzyka walki: gra, gdy zywy boss jest w poblizu; w fazie 2 inny utwor. */
    private static void selectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        var bosses = mc.level.getEntitiesOfClass(TheZeroBoss.class, mc.player.getBoundingBox().inflate(48), TheZeroBoss::isAlive);
        if (bosses.isEmpty()) return;
        boolean phaseTwo = bosses.stream().anyMatch(TheZeroBoss::isPhaseTwo);
        event.overrideMusic(new Music(phaseTwo ? TheZeroMod.MUSIC_2 : TheZeroMod.MUSIC_1, 0, 0, true));
    }
}
