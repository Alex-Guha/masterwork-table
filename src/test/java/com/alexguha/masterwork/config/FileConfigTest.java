/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@link FileConfig}: the file NeoForge writes reads the same, and a missing or broken one is written with defaults */
class FileConfigTest {
    @TempDir
    Path dir;

    @Test
    void missingFileIsWrittenWithTheDefaults() throws IOException {
        Path file = dir.resolve("masterwork-common.toml");
        FileConfig config = new FileConfig(file);
        assertEquals(MasterworkConfig.ExclusiveMode.PER_RECIPE, config.exclusiveMode());
        assertEquals(8, config.maxRadius());
        MasterworkConfig.CONVERSIONS.forEach(name -> assertTrue(config.conversion(name), name));
        String written = Files.readString(file);
        assertTrue(written.contains("exclusive_mode = \"PER_RECIPE\""), written);
        assertTrue(written.contains("[conversions]"), written);
        // what it wrote reads back as the same values
        FileConfig again = new FileConfig(file);
        assertEquals(8, again.maxRadius());
        assertTrue(again.conversion("beacon"));
    }

    @Test
    void readsNeoForgesFile() throws IOException {
        // as NeoForge writes it: comments, a tab before the section's keys
        Path file = dir.resolve("masterwork-common.toml");
        Files.writeString(file, """
            #Whether a Masterwork recipe removes every other recipe making its item
            #Allowed Values: NEVER, PER_RECIPE, ALWAYS
            exclusive_mode = "ALWAYS"
            #Range: 1 ~ 16
            max_radius = 12

            [conversions]
            \t#The beacon's recipe
            \tbeacon = false
            \tconduit = true
            \tmace = false
            """);
        FileConfig config = new FileConfig(file);
        assertEquals(MasterworkConfig.ExclusiveMode.ALWAYS, config.exclusiveMode());
        assertEquals(12, config.maxRadius());
        assertFalse(config.conversion("beacon"));
        assertTrue(config.conversion("conduit"));
        assertFalse(config.conversion("mace"));
        assertFalse(config.conversion("no_such_conversion"));
    }

    @Test
    void invalidValuesTakeTheirDefaultsAndTheFileIsRepaired() throws IOException {
        Path file = dir.resolve("masterwork-common.toml");
        Files.writeString(file, """
            exclusive_mode = "SOMETIMES"
            max_radius = 40
            [conversions]
            beacon = false
            """);
        FileConfig config = new FileConfig(file);
        assertEquals(MasterworkConfig.ExclusiveMode.PER_RECIPE, config.exclusiveMode());
        assertEquals(8, config.maxRadius());
        assertFalse(config.conversion("beacon"));   // the valid value is kept
        assertTrue(config.conversion("conduit"));   // missing: its default
        String written = Files.readString(file);
        assertTrue(written.contains("beacon = false"), written);
        assertTrue(written.contains("max_radius = 8"), written);
        assertTrue(written.contains("conduit = true"), written);
    }

    @Test
    void setWritesTheFileAndKeepsWhatItDoesNotName() throws IOException {
        Path file = dir.resolve("masterwork-common.toml");
        FileConfig config = new FileConfig(file);
        config.set(MasterworkConfig.ExclusiveMode.ALWAYS, 40, java.util.Map.of("conduit", false, "nothing", false));
        assertEquals(MasterworkConfig.ExclusiveMode.ALWAYS, config.exclusiveMode());
        assertEquals(16, config.maxRadius(), "a radius past the range is held to it");
        assertFalse(config.conversion("conduit"));
        assertTrue(config.conversion("beacon"), "a conversion not named keeps its value");
        assertFalse(config.conversion("nothing"), "an unknown name is not added");
        // the file holds it: another reader (the server, a later game) sees the same
        FileConfig again = new FileConfig(file);
        assertEquals(MasterworkConfig.ExclusiveMode.ALWAYS, again.exclusiveMode());
        assertEquals(16, again.maxRadius());
        assertFalse(again.conversion("conduit"));
        assertTrue(again.conversion("beacon"));
    }
}
