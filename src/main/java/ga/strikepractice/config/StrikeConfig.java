package ga.strikepractice.config;

import dev.dejvokep.boostedyaml.YamlDocument;
import dev.dejvokep.boostedyaml.libs.org.snakeyaml.engine.v2.common.ScalarStyle;
import dev.dejvokep.boostedyaml.settings.Settings;
import dev.dejvokep.boostedyaml.settings.dumper.DumperSettings;
import dev.dejvokep.boostedyaml.settings.general.GeneralSettings;
import dev.dejvokep.boostedyaml.settings.loader.LoaderSettings;
import dev.dejvokep.boostedyaml.settings.updater.UpdaterSettings;
import dev.dejvokep.boostedyaml.utils.format.Formatter;

import ga.strikepractice.api.APIClass;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

@APIClass
public final class StrikeConfig extends YamlDocument {
    private static final Formatter<ScalarStyle, String> CONFIG_FORMATTER =
            (tag, ignoredKey, nodeRole, scalarStyle) -> scalarStyle;

    public StrikeConfig(File file, InputStream inputStream) throws IOException {
        this(file, inputStream, true);
    }

    public StrikeConfig(File file, InputStream inputStream, boolean autoUpdate) throws IOException {
        super(file, inputStream, new Settings[] {
            GeneralSettings.builder().setSerializer(BukkitSerializer.getInstance()).build(),
                    LoaderSettings.builder().setAutoUpdate(autoUpdate).build(),
                    DumperSettings.builder().setScalarFormatter(CONFIG_FORMATTER).build(),
                    UpdaterSettings.builder().setAutoSave(autoUpdate).build()
        });
    }

    public boolean save() {
        return this.save("Undefined Message");
    }

    public boolean save(String errorMessage) {
        try {
            return super.save();
        } catch (IOException ioException) {
            throw new RuntimeException(errorMessage, ioException);
        }
    }

    public boolean reload() {
        return this.reload("Failed while reloading file: " + Objects.requireNonNull(this.getFile()).getPath());
    }

    public boolean reload(String errorMessage) {
        try {
            return super.reload();
        } catch (IOException ioException) {
            throw new RuntimeException(errorMessage, ioException);
        }
    }
}
