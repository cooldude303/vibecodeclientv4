package com.flexclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import com.flexclient.module.Hitbox;
import com.flexclient.module.Modules;

/** Applies the configured hitbox multiplier to selected living entities in integrated single-player. */
@Mixin(Entity.class)
public abstract class PlayerHitboxMixin {
	@Inject(method = "getBoundingBox", at = @At("RETURN"), cancellable = true)
	private void flexclient$scalePlayerHitbox(CallbackInfoReturnable<AABB> cir) {
		Object self = this;
		if (!(self instanceof LivingEntity entity)) return;

		Minecraft client = Minecraft.getInstance();
		if (!Modules.HITBOX.isEnabled() || client.player == null || entity == client.player
				|| !client.hasSingleplayerServer()) return;

		if (!Modules.HITBOX.targets.allows(entity, client.player)) return;
		double scale = Math.max(Hitbox.MIN_SIZE,
				Math.min(Hitbox.MAX_SIZE, Modules.HITBOX.size));
		if (scale <= 1.0D) return;

		AABB box = cir.getReturnValue();
		double centerX = (box.minX + box.maxX) * 0.5D;
		double centerZ = (box.minZ + box.maxZ) * 0.5D;
		double halfWidth = (box.maxX - box.minX) * 0.5D * scale;
		double height = (box.maxY - box.minY) * scale;
		cir.setReturnValue(new AABB(centerX - halfWidth, box.minY, centerZ - halfWidth,
				centerX + halfWidth, box.minY + height, centerZ + halfWidth));
	}
}
