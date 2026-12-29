package com.flexclient.module;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;

/** Shared target-category selection used by combat modules. Players are the safe default. */
public final class EntitySelection {
	public boolean players = true;
	public boolean hostile;
	public boolean passive;
	public boolean ambient;
	public boolean aquatic;
	public boolean other;

	public boolean allows(Entity entity, Entity localPlayer) {
		if (!(entity instanceof LivingEntity) || entity == localPlayer || !entity.isAlive()) return false;
		if (entity instanceof Player) return players;
		if (!(entity instanceof Mob mob)) return other;

		MobCategory category = mob.getType().getCategory();
		return switch (category) {
			case MONSTER -> hostile;
			case CREATURE -> passive;
			case AMBIENT -> ambient;
			case WATER_CREATURE, WATER_AMBIENT, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> aquatic;
			default -> other;
		};
	}
}
