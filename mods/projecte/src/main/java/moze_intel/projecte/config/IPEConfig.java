package moze_intel.projecte.config;

import moze_intel.projecte.config.value.CachedValue;

public interface IPEConfig {

	String getFileName();

	PEConfigSpec getConfigSpec();

	default boolean isLoaded() {
		return getConfigSpec().isLoaded();
	}

	PEConfigType getConfigType();

	void clearCache(boolean unloading);

	<T> void addCachedValue(CachedValue<T> configValue);
}