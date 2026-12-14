package moze_intel.projecte.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import java.util.List;
import moze_intel.projecte.config.PEConfigSpec.ConfigValue;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ProjectE's config spec")
class PEConfigSpecTest {

	private record Layout(PEConfigSpec spec, ConfigValue<Boolean> flag, ConfigValue<Integer> count, ConfigValue<Double> ratio) {
	}

	private static Layout layout() {
		PEConfigSpec.Builder builder = new PEConfigSpec.Builder();
		builder.comment("Section comment").push("section");
		ConfigValue<Boolean> flag = builder.comment("A flag").define("flag", true);
		ConfigValue<Integer> count = builder.comment("A count").defineInRange("count", 5, 0, 10);
		ConfigValue<Double> ratio = builder.defineInRange("ratio", 0.5, 0.1, 1.0);
		builder.pop();
		return new Layout(builder.build(), flag, count, ratio);
	}

	@Test
	@DisplayName("Values cannot be read before the config loads; defaults can")
	void notLoaded() {
		Layout layout = layout();
		Assertions.assertFalse(layout.spec().isLoaded());
		Assertions.assertThrows(IllegalStateException.class, () -> layout.count().get());
		Assertions.assertEquals(5, layout.count().getDefault());
	}

	@Test
	@DisplayName("An empty config gets every default and comment")
	void fillsDefaults() {
		Layout layout = layout();
		CommentedConfig config = TomlFormat.newConfig();
		layout.spec().setConfig(config);
		Assertions.assertTrue(layout.flag().get());
		Assertions.assertEquals(5, layout.count().get());
		Assertions.assertEquals(0.5, layout.ratio().get());
		Assertions.assertEquals("Section comment", config.getComment(List.of("section")));
		Assertions.assertEquals("A count\nRange: 0 ~ 10", config.getComment(List.of("section", "count")));
		Assertions.assertEquals(0, layout.spec().correct(config), "A corrected config needs no further changes");
	}

	@Test
	@DisplayName("Invalid entries are reset, numbers of another width converted, valid ones kept")
	void correctsInvalidEntries() {
		Layout layout = layout();
		CommentedConfig config = TomlFormat.instance().createParser().parse("""
				[section]
				flag = "false"
				count = 42
				ratio = 1
				""");
		layout.spec().setConfig(config);
		Assertions.assertFalse(layout.flag().get());
		Assertions.assertEquals(5, layout.count().get());
		Assertions.assertEquals(1.0, layout.ratio().get());
	}

	@Test
	@DisplayName("Setting a value updates the config and the cache; reloading clears the cache")
	void setAndReload() {
		Layout layout = layout();
		CommentedConfig config = TomlFormat.newConfig();
		layout.spec().setConfig(config);
		layout.count().set(7);
		Assertions.assertEquals(7, layout.count().get());
		Assertions.assertEquals(7, config.<Integer>get(List.of("section", "count")));
		CommentedConfig other = TomlFormat.newConfig();
		other.set(List.of("section", "count"), 3);
		layout.spec().setConfig(other);
		Assertions.assertEquals(3, layout.count().get());
		layout.spec().setConfig(null);
		Assertions.assertFalse(layout.spec().isLoaded());
	}
}
