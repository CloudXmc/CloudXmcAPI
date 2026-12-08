package cn.cloudxmc.apiguard.ban;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** 只读原版 UUID 封禁文件；严格解析整份快照，避免半写入文件造成误解封。 */
public final class VanillaBanList {
    private static final int MAX_BYTES = 16 * 1024 * 1024;
    private static final int MAX_ENTRIES = 100000;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss Z", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);
    private VanillaBanList() {}

    public static Map<UUID, Long> read(Path file, long now) throws IOException {
        if (Files.size(file) > MAX_BYTES) throw new IOException("ban-file-too-large");
        byte[] bytes;
        try (var input = Files.newInputStream(file)) { bytes = input.readNBytes(MAX_BYTES + 1); }
        if (bytes.length > MAX_BYTES) throw new IOException("ban-file-too-large");
        return parse(new String(bytes, StandardCharsets.UTF_8), now);
    }

    public static Map<UUID, Long> parse(String json, long now) throws IOException {
        if (json.length() > MAX_BYTES) throw new IOException("ban-file-too-large");
        Map<UUID, Long> result = new HashMap<>();
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            reader.setLenient(false);
            reader.beginArray();
            int count = 0;
            while (reader.hasNext()) {
                if (++count > MAX_ENTRIES) throw new IOException("ban-entry-capacity");
                String uuid = null, expires = null;
                reader.beginObject();
                while (reader.hasNext()) {
                    String field = reader.nextName();
                    if ("uuid".equals(field)) {
                        if (uuid != null || reader.peek() != JsonToken.STRING) throw new IOException("invalid-ban-uuid");
                        uuid = reader.nextString();
                    } else if ("expires".equals(field)) {
                        if (expires != null || reader.peek() != JsonToken.STRING) throw new IOException("invalid-ban-expiry");
                        expires = reader.nextString();
                    } else reader.skipValue();
                }
                reader.endObject();
                if (uuid == null || expires == null) throw new IOException("incomplete-ban-entry");
                UUID id = UUID.fromString(uuid);
                if (!id.toString().equalsIgnoreCase(uuid)) throw new IOException("invalid-ban-uuid");
                long end = "forever".equalsIgnoreCase(expires) ? Long.MAX_VALUE
                        : OffsetDateTime.parse(expires, DATE).toInstant().toEpochMilli();
                if (end > now) result.merge(id, end, Math::max);
            }
            reader.endArray();
            if (reader.peek() != JsonToken.END_DOCUMENT) throw new IOException("trailing-ban-data");
        } catch (RuntimeException invalid) { throw new IOException("invalid-ban-file", invalid); }
        return Map.copyOf(result);
    }
}
