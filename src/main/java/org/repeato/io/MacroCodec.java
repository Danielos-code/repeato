package org.repeato.io;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.repeato.model.Macro;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Liest und schreibt Makrodateien (`docs/plan.md` §5). Prüft {@code formatVersion} vor der
 * eigentlichen Deserialisierung, damit eine zu neue Datei eine klare Meldung statt eines
 * kryptischen Jackson-Fehlers erzeugt.
 */
public class MacroCodec {

    public static final int CURRENT_FORMAT_VERSION = 1;

    private final ObjectMapper mapper;

    public MacroCodec() {
        this.mapper = JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .enable(SerializationFeature.INDENT_OUTPUT)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                // sonst normalisiert Jackson jeden OffsetDateTime beim Lesen/Schreiben auf UTC
                // und verfälscht den ursprünglich aufgezeichneten Offset
                .disable(SerializationFeature.WRITE_DATES_WITH_CONTEXT_TIME_ZONE)
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                // zentrale Stelle für "optionale Felder fehlen im JSON statt null zu sein" —
                // Aktionsklassen brauchen dafür keine eigenen @JsonInclude-Annotationen mehr
                .serializationInclusion(JsonInclude.Include.NON_NULL)
                .build();
    }

    public Macro read(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return read(in);
        }
    }

    public Macro read(InputStream in) throws IOException {
        JsonNode root = mapper.readTree(in);
        JsonNode versionNode = root.get("formatVersion");
        int found = versionNode != null ? versionNode.asInt() : 0;
        if (found > CURRENT_FORMAT_VERSION) {
            throw new UnsupportedFormatVersionException(found, CURRENT_FORMAT_VERSION);
        }
        return mapper.treeToValue(root, Macro.class);
    }

    public Macro readFromString(String json) throws IOException {
        return read(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }

    public void write(Path path, Macro macro) throws IOException {
        mapper.writeValue(path.toFile(), macro);
    }

    public String writeToString(Macro macro) throws IOException {
        return mapper.writeValueAsString(macro);
    }
}
