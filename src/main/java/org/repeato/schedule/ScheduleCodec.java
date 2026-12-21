package org.repeato.schedule;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.repeato.io.UnsupportedFormatVersionException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Objects;

/**
 * Liest und schreibt {@code schedule.json} (`docs/plan.md` §13) — gleiches Muster wie
 * {@link org.repeato.io.MacroCodec}: {@code formatVersion}-Vorabprüfung vor der eigentlichen
 * Deserialisierung.
 */
public class ScheduleCodec {

    public static final int CURRENT_FORMAT_VERSION = 1;

    private final ObjectMapper mapper;

    public ScheduleCodec() {
        this.mapper = JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .enable(SerializationFeature.INDENT_OUTPUT)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(SerializationFeature.WRITE_DATES_WITH_CONTEXT_TIME_ZONE)
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .serializationInclusion(JsonInclude.Include.NON_NULL)
                .build();
    }

    public Schedule read(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return read(in);
        }
    }

    public Schedule read(InputStream in) throws IOException {
        JsonNode root = mapper.readTree(in);
        JsonNode versionNode = root.get("formatVersion");
        int found = versionNode != null ? versionNode.asInt() : 0;
        if (found > CURRENT_FORMAT_VERSION) {
            throw new UnsupportedFormatVersionException(found, CURRENT_FORMAT_VERSION);
        }
        Schedule schedule = mapper.treeToValue(root, Schedule.class);
        if (schedule == null) {
            throw new IOException("Die Datei enthält keinen Zeitplan");
        }
        // Von Hand bearbeitete Dateien (`docs/plan.md` §38): kein Aufrufer soll mit null rechnen müssen
        if (schedule.entries == null) {
            schedule.entries = new ArrayList<>();
        }
        schedule.entries.removeIf(Objects::isNull);
        return schedule;
    }

    public Schedule readFromString(String json) throws IOException {
        return read(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }

    public void write(Path path, Schedule schedule) throws IOException {
        mapper.writeValue(path.toFile(), schedule);
    }

    public String writeToString(Schedule schedule) throws IOException {
        return mapper.writeValueAsString(schedule);
    }
}
