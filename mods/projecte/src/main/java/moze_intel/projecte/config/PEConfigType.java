package moze_intel.projecte.config;

/**
 * When a config file loads and who reads it.
 */
public enum PEConfigType {
	/**
	 * Loaded at startup on the physical client only.
	 */
	CLIENT,
	/**
	 * Loaded at startup on both sides; not synced.
	 */
	COMMON,
	/**
	 * Loaded when a server starts, and sent to clients on other machines when they join.
	 */
	SERVER
}
