package com.thezero.client;

import com.thezero.TheZeroBoss;
import com.thezero.TheZeroMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public class ZeroRenderer extends MobRenderer<TheZeroBoss, ZeroRenderState, ZeroModel> {
    private static final Identifier BODY = TheZeroMod.id("textures/entity/the_zero.png");
    private static final Identifier EYES = TheZeroMod.id("textures/entity/eyes.png");
    private static final Identifier EYES_RAGE = TheZeroMod.id("textures/entity/eyes_rage.png");

    public ZeroRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ZeroModel(ctx.bakeLayer(ZeroModel.LAYER)), 0.7F);
        addLayer(new LivingEntityEmissiveLayer<>(this,
                s -> s.phaseTwo ? EYES_RAGE : EYES,
                (s, age) -> 1.0F,
                new ZeroModel(ctx.bakeLayer(ZeroModel.LAYER)), RenderTypes::entityTranslucentEmissive, false));
    }

    @Override
    public ZeroRenderState createRenderState() {
        return new ZeroRenderState();
    }

    @Override
    public void extractRenderState(TheZeroBoss entity, ZeroRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.phaseTwo = entity.isPhaseTwo();
        state.casting = entity.isCasting();
    }

    @Override
    public Identifier getTextureLocation(ZeroRenderState state) {
        return BODY;
    }
}
