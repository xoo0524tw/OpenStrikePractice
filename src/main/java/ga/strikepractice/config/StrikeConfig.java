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
            (var0, var1, var2, var3) -> var3;

    public StrikeConfig(File var1, InputStream var2) throws IOException {
        this(var1, var2, true);
    }

    public StrikeConfig(File var1, InputStream var2, boolean var3) throws IOException {
        super(
                var1,
                var2,
                new Settings[] {
                    GeneralSettings.builder().setSerializer(BukkitSerializer.getInstance()).build(),
                    LoaderSettings.builder().setAutoUpdate(var3).build(),
                    DumperSettings.builder().setScalarFormatter(CONFIG_FORMATTER).build(),
                    UpdaterSettings.builder().setAutoSave(var3).build()
                });
    }

    public boolean save() {
        return this.save("Undefined Message");
    }

    public boolean save(String var1) {
        try {
            return super.save();
        } catch (IOException var3) {
            throw new RuntimeException(var1, var3);
        }
    }

    public boolean reload() {
        return this.reload(
                "Failed while reloading file: " + Objects.requireNonNull(this.getFile()).getPath());
    }

    public boolean reload(String var1) {
        try {
            return super.reload();
        } catch (IOException var3) {
            throw new RuntimeException(var1, var3);
        }
    }
}
