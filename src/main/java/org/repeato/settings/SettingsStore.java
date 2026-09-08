package org.repeato.settings;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Liest und schreibt {@code ~/.repeato/settings.json} (`docs/plan.md` §15). */
public class SettingsStore {

    private final Path file;
    private final ObjectMapper mapper = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    public SettingsStore(Path root) {
        this.file = root.resolve("settings.json");
    }

    public synchronized Settings load() throws IOException {
        if (!Files.exists(file)) {
            return new Settings();
        }
        return mapper.readValue(file.toFile(), Settings.class);
    }

    public synchronized void save(Settings settings) throws IOException {
        Files.createDirectories(file.getParent());
        mapper.writeValue(file.toFile(), settings);
    }
}
