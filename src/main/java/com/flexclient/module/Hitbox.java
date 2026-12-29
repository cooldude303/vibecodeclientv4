package com.flexclient.module;

/** Enlarges other player entity bounds in the local integrated single-player world only. */
public final class Hitbox extends Module {
	public static final double MIN_SIZE = 1.0D;
	public static final double MAX_SIZE = 3.0D;

	/** Multiplier applied to the normal player bounding-box dimensions. */
	public double size = 1.0D;
	public final EntitySelection targets = new EntitySelection();

	Hitbox() {
		super("hitbox", "Hitbox", "Adjust player entity hitbox size (single-player only)");
	}

	@Override
	public boolean hasSettings() { return true; }
}
