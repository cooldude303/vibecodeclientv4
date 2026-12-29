package com.flexclient.module;

/** A feature that can be switched on and off from the menu. */
public abstract class Module {
	private final String id;
	private final String name;
	private final String description;
	private boolean enabled;

	protected Module(String id, String name, String description) {
		this.id = id;
		this.name = name;
		this.description = description;
	}

	public String id() {
		return id;
	}

	public String name() {
		return name;
	}

	public String description() {
		return description;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public boolean hasSettings() {
		return false;
	}
}
