package ga.strikepractice;

import ga.strikepractice.config.StrikeConfig;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class StrikeConfigTest {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private StrikeConfig load(File file, String defaults, boolean update) throws IOException {
        return new StrikeConfig(file, new ByteArrayInputStream(defaults.getBytes(StandardCharsets.UTF_8)), update);
    }

    @Test
    public void updatingDefaultsKeepsPlayerDefinedSettingsAcrossRestarts() throws IOException {
        File file = folder.newFile("config.yml");
        String location = "0.5, 64.0, 0.5, 0.0, 0.0, world";
        StrikeConfig initial = load(file, "enabled: true\n", true);
        initial.set("editing-place", location);
        initial.set("custom.value", "preserved");
        initial.set("enabled", false);
        assertTrue(initial.save());

        StrikeConfig updated = load(file, "enabled: true\nnew-setting: added\n", true);
        assertEquals(location, updated.getString("editing-place"));
        assertEquals("preserved", updated.getString("custom.value"));
        assertEquals(Boolean.FALSE, updated.get("enabled"));
        assertEquals("added", updated.getString("new-setting"));

        StrikeConfig reopened = load(file, "enabled: true\n", false);
        assertEquals(location, reopened.getString("editing-place"));
        assertEquals("added", reopened.getString("new-setting"));
    }

    @Test
    public void disabledUpdatesLeaveExistingFileUntouched() throws IOException {
        File file = folder.newFile("config.yml");
        String original = "custom: old\n";
        Files.write(file.toPath(), original.getBytes(StandardCharsets.UTF_8));
        StrikeConfig config = load(file, "new-setting: added\n", false);
        assertEquals("old", config.getString("custom"));
        assertNull(config.get("missing"));
        assertEquals(original, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
    }
}
