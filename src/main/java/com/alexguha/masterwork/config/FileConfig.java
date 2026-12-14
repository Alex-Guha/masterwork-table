/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.config;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;

/**
 * {@link MasterworkConfig} kept in {@code masterwork-common.toml} by our own code, for loaders without a config system
 * (Fabric): the same file, keys and comments as NeoForge's, so a pack's file works on every loader. Only the TOML this
 * file needs is read (comments, one {@code [section]} level, strings, booleans and integers). A missing file is
 * written with the defaults; a missing or invalid value takes its default and the file is written again, keeping the
 * valid values. Edits apply without a restart: the file is read again when it changes, at most once a second, so
 * recipes see the new values at the next {@code /reload} or world load, as on NeoForge.
 */
public final class FileConfig implements MasterworkConfig {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long RECHECK_NANOS = 1_000_000_000L;
    private static final int DEFAULT_RADIUS = 8;
    private static final int MIN_RADIUS = 1;
    private static final int MAX_RADIUS = 16;

    private final Path file;
    private FileTime readAt;
    private long checkedAt;
    private boolean checkedOnce;
    private ExclusiveMode exclusiveMode = ExclusiveMode.PER_RECIPE;
    private int maxRadius = DEFAULT_RADIUS;
    private final Map<String, Boolean> conversions = new LinkedHashMap<>();

    public FileConfig(Path file) {
        this.file = file;
        CONVERSIONS.forEach(name -> conversions.put(name, true));
    }

    @Override
    public synchronized ExclusiveMode exclusiveMode() {
        refresh();
        return exclusiveMode;
    }

    @Override
    public synchronized boolean conversion(String name) {
        refresh();
        return conversions.getOrDefault(name, false);
    }

    @Override
    public synchronized int maxRadius() {
        refresh();
        return maxRadius;
    }

    @Override
    public synchronized void set(ExclusiveMode exclusiveMode, int maxRadius, Map<String, Boolean> conversions) {
        refresh();
        this.exclusiveMode = exclusiveMode;
        this.maxRadius = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, maxRadius));
        conversions.forEach((name, on) -> {
            if (this.conversions.containsKey(name)) {
                this.conversions.put(name, on);
            }
        });
        try {
            write();
            readAt = Files.getLastModifiedTime(file);
        } catch (IOException e) {
            LOGGER.error("Could not write {}; the table uses the new values until the game closes", file, e);
        }
    }

    /** Reads the file if it changed since it was last read, at most once a second; writes it if it is missing */
    private void refresh() {
        long now = System.nanoTime();
        if (checkedOnce && now - checkedAt < RECHECK_NANOS) {
            return;
        }
        checkedOnce = true;
        checkedAt = now;
        try {
            if (!Files.exists(file)) {
                write();
                readAt = Files.getLastModifiedTime(file);
                return;
            }
            FileTime modified = Files.getLastModifiedTime(file);
            if (modified.equals(readAt)) {
                return;
            }
            readAt = modified;
            if (!read(Files.readAllLines(file, StandardCharsets.UTF_8))) {
                write();
                readAt = Files.getLastModifiedTime(file);
            }
        } catch (IOException e) {
            LOGGER.error("Could not read or write {}; the table uses the values it had", file, e);
        }
    }

    /** Takes the values in {@code lines}; false if any was missing or invalid (it keeps its default) */
    private boolean read(List<String> lines) {
        Map<String, String> values = new LinkedHashMap<>();
        String section = "";
        for (String raw : lines) {
            String line = stripComment(raw).strip();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).strip() + ".";
                continue;
            }
            int equals = line.indexOf('=');
            if (equals > 0) {
                values.put(section + line.substring(0, equals).strip(), line.substring(equals + 1).strip());
            }
        }
        boolean complete = true;
        ExclusiveMode mode = ExclusiveMode.PER_RECIPE;
        String modeValue = unquote(values.get("exclusive_mode"));
        try {
            mode = ExclusiveMode.valueOf(modeValue == null ? "" : modeValue.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            complete = invalid("exclusive_mode", values.get("exclusive_mode"));
        }
        int radius = DEFAULT_RADIUS;
        try {
            radius = Integer.parseInt(values.getOrDefault("max_radius", ""));
            if (radius < MIN_RADIUS || radius > MAX_RADIUS) {
                complete = invalid("max_radius", values.get("max_radius"));
                radius = DEFAULT_RADIUS;
            }
        } catch (NumberFormatException e) {
            complete = invalid("max_radius", values.get("max_radius"));
        }
        Map<String, Boolean> read = new LinkedHashMap<>();
        for (String name : CONVERSIONS) {
            String value = values.get("conversions." + name);
            if ("true".equals(value) || "false".equals(value)) {
                read.put(name, Boolean.parseBoolean(value));
            } else {
                complete = invalid("conversions." + name, value);
                read.put(name, true);
            }
        }
        exclusiveMode = mode;
        maxRadius = radius;
        conversions.putAll(read);
        return complete;
    }

    private boolean invalid(String key, String value) {
        if (value != null) {
            LOGGER.warn("{}: {} = {} is not a valid value; the default is used", file.getFileName(), key, value);
        }
        return false;
    }

    private void write() throws IOException {
        StringBuilder out = new StringBuilder();
        out.append("#Whether a Masterwork recipe removes every other recipe making its item, so that the table is the only\n")
            .append("#way to make it: NEVER, PER_RECIPE (as each recipe's \"exclusive\" says, true unless set false) or ALWAYS.\n")
            .append("#Applies at the next /reload or world load.\n")
            .append("#Allowed Values: NEVER, PER_RECIPE, ALWAYS\n")
            .append("exclusive_mode = \"").append(exclusiveMode.name()).append("\"\n")
            .append("#How far around the table storage counts, in blocks (a cube): 8 by default, up to 16\n")
            .append("#Range: ").append(MIN_RADIUS).append(" ~ ").append(MAX_RADIUS).append('\n')
            .append("max_radius = ").append(maxRadius).append("\n\n")
            .append("#Vanilla recipes the table takes over: the vanilla recipe is removed and the same recipe added to\n")
            .append("#the table. Applies at the next /reload or world load.\n")
            .append("[conversions]\n");
        conversions.forEach((name, on) -> out.append("\t#The ").append(name).append("'s recipe\n")
            .append('\t').append(name).append(" = ").append(on).append('\n'));
        Files.createDirectories(file.getParent());
        Files.writeString(file, out.toString(), StandardCharsets.UTF_8);
    }

    /** The line without a {@code #} comment (a {@code #} inside a string stays) */
    private static String stripComment(String line) {
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (c == '#' && !quoted) {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private static String unquote(String value) {
        if (value != null && value.length() >= 2
                && (value.startsWith("\"") && value.endsWith("\"") || value.startsWith("'") && value.endsWith("'"))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }
}
