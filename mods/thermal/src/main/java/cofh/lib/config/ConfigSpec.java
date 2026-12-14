package cofh.lib.config;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.io.WritingMode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * A built config: its values and section comments. {@link #load(Path)} reads a TOML file, corrects missing or
 * out-of-range entries to their defaults, and writes the file back.
 */
public class ConfigSpec {

    private final List<ConfigValue<?>> values;
    private final Map<List<String>, String> sectionComments;

    ConfigSpec(List<ConfigValue<?>> values, Map<List<String>, String> sectionComments) {

        this.values = values;
        this.sectionComments = sectionComments;
    }

    public boolean isEmpty() {

        return values.isEmpty();
    }

    public void load(Path path) {

        try {
            Files.createDirectories(path.getParent());
        } catch (Exception ignored) {
            // The file builder reports the real error.
        }
        try (CommentedFileConfig file = CommentedFileConfig.builder(path).sync().preserveInsertionOrder().writingMode(WritingMode.REPLACE).build()) {
            file.load();
            boolean changed = false;
            for (ConfigValue<?> value : values) {
                changed |= apply(file, value);
            }
            for (Map.Entry<List<String>, String> entry : sectionComments.entrySet()) {
                if (!entry.getValue().equals(file.getComment(entry.getKey()))) {
                    file.setComment(entry.getKey(), entry.getValue());
                    changed = true;
                }
            }
            if (changed || !Files.exists(path)) {
                file.save();
            }
        }
    }

    private static <T> boolean apply(CommentedFileConfig file, ConfigValue<T> value) {

        boolean changed = false;
        T corrected = value.correct(file.get(value.path));
        if (corrected == null) {
            corrected = value.getDefault();
            file.set(value.path, corrected);
            changed = true;
        }
        value.set(corrected);
        if (value.comment != null && !value.comment.equals(file.getComment(value.path))) {
            file.setComment(value.path, value.comment);
            changed = true;
        }
        return changed;
    }

}
