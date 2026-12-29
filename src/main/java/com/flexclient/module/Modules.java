package com.flexclient.module;

import java.util.List;

/** Every module in the client. To add one, create a subclass of Module and list it in ALL. */
public final class Modules {
	public static final Highlighter HIGHLIGHTER = new Highlighter();
	public static final NpcAssist NPC_ASSIST = new NpcAssist();
	public static final AimAssist AIM_ASSIST = new AimAssist();
	public static final Hitbox HITBOX = new Hitbox();
	public static final FallAlert FALL_ALERT = new FallAlert();

	public static final List<Module> ALL = List.of(HIGHLIGHTER, NPC_ASSIST, AIM_ASSIST, HITBOX, FALL_ALERT);

	private Modules() {
	}
}
