package com.flexclient.module;

import java.awt.Color;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Outlines every other player entity, through walls. */
public final class Highlighter extends Module {
	/** Orchid: a colour that almost nothing in Minecraft's landscape uses. */
	public static final float DEFAULT_HUE = 0.81F;
	public static final float DEFAULT_SATURATION = 0.62F;
	public static final float DEFAULT_BRIGHTNESS = 1.0F;

	public float hue = DEFAULT_HUE;
	public float saturation = DEFAULT_SATURATION;
	public float brightness = DEFAULT_BRIGHTNESS;
	public boolean tracers = false;
	public boolean counter = true;

	Highlighter() {
		super("highlighter", "Highlighter", "Outline players through walls");
	}

	@Override
	public boolean hasSettings() {
		return true;
	}

	public boolean shouldHighlight(Entity entity) {
		return isEnabled() && entity instanceof Player && entity != Minecraft.getInstance().player;
	}

	/** The chosen colour as opaque ARGB. */
	public int color() {
		return Color.HSBtoRGB(hue, saturation, brightness) | 0xFF000000;
	}
}
