package com.flexclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.client.renderer.extract.LevelExtractor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.flexclient.module.Modules;

/** Stops players in hidden chunk sections (caves, behind hills) being skipped. */
@Mixin(LevelExtractor.class)
public class LevelExtractorMixin {
	@ModifyExpressionValue(method = "isEntityVisible", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiledAndVisible(Lnet/minecraft/core/BlockPos;J)Z"))
	private boolean flexClient$ignoreOcclusion(boolean original) {
		return original || Modules.HIGHLIGHTER.isEnabled();
	}
}
