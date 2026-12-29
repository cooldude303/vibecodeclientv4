package com.flexclient.module;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;

import net.minecraft.world.phys.EntityHitResult;

/** Performs a normal client-side attack input against a player-like NPC in single-player only. */
public final class NpcAssist extends Module {
	public static final double MIN_RANGE = 1.0D;
	public static final double MAX_RANGE = 6.0D;
	public static final float MIN_CHARGE = 0.90F;
	public static final float MAX_CHARGE = 1.00F;

	/** User-configurable reach; vanilla attack cooldown and item attack speed are never overridden. */
	public double range = 4.5D;
	/** Minimum vanilla attack-strength scale required before using the normal attack input. */
	public float chargeThreshold = 0.90F;
	public final EntitySelection targets = new EntitySelection();

	NpcAssist() {
		super("npc_assist", "NPC Assist", "Attack targeted NPCs when your sword is charged");
	}

	@Override
	public boolean hasSettings() {
		return true;
	}

	public void tick(Minecraft client) {
		if (!isEnabled() || client.player == null || client.level == null
				|| client.gui.screen() != null || !client.hasSingleplayerServer()) {
			return;
		}

		if (!(client.hitResult instanceof EntityHitResult hit)) return;
		Entity target = hit.getEntity();
		if (!targets.allows(target, client.player)) return;
		if (client.player.distanceToSqr(target) > range * range) return;
		if (!client.player.getMainHandItem().is(ItemTags.SWORDS)) return;

		float charge = client.player.getAttackStrengthScale(0.0F);
		if (charge >= chargeThreshold && charge <= 1.00F) {
			// Use Minecraft's ordinary attack input path rather than constructing packets.
			client.gameMode.attack(client.player, target);
		}
	}
}
