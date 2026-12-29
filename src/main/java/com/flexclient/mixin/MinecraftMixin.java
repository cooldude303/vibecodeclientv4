package com.flexclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.flexclient.module.Modules;

/** Turns on the vanilla glowing outline for highlighted players. Client-side only. */
@Mixin(Minecraft.class)
public class MinecraftMixin {
	@ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
	private boolean flexClient$glow(boolean original, Entity entity) {
		return original || Modules.HIGHLIGHTER.shouldHighlight(entity);
	}
}
