package com.flexclient.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.flexclient.module.Modules;

/** Colours the outline, and keeps highlighted players drawn at long range. */
@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void flexClient$color(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo ci) {
		if (Modules.HIGHLIGHTER.shouldHighlight(entity)) {
			state.outlineColor = Modules.HIGHLIGHTER.color();
		}
	}

	/** Vanilla skips distant entities. Keep highlighted ones, as long as they are on screen. */
	@Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
	private void flexClient$anyDistance(Entity entity, Frustum culler, double camX, double camY, double camZ,
			float partialTicks, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && Modules.HIGHLIGHTER.shouldHighlight(entity)
				&& culler.isVisible(entity.getBoundingBox())) {
			cir.setReturnValue(true);
		}
	}
}
