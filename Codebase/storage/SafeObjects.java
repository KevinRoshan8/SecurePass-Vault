package storage;

import java.io.*;
import java.util.Set;

/** Only stream classes used by the two documented legacy object graphs are accepted. */
final class SafeObjects {
    static final int MAX_BYTES = 32 * 1024 * 1024;
    private static final Set<String> COMMON = Set.of("java.lang.String", "java.util.ArrayList",
            "[Ljava.lang.Object;", "java.time.Ser", "java.time.LocalDateTime", "java.util.UUID");
    private static final Set<String> REGISTRY = Set.of("java.util.HashMap", "[Ljava.util.Map$Entry;",
            "[B", "authentication.User", "models.CredentialRecord", "models.ActivityLogEntry",
            "models.ActivityLogEntry$Category", "java.lang.Enum");

    static Object read(byte[] data, boolean registry) throws IOException, ClassNotFoundException {
        if (data.length > MAX_BYTES) throw new IOException("File exceeds the supported size.");
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(data))) {
            in.setObjectInputFilter(info -> {
                if (info.depth() > 20 || info.references() > 250000 || info.streamBytes() > MAX_BYTES
                        || info.arrayLength() > (info.serialClass() == byte[].class ? MAX_BYTES : 100000))
                    return ObjectInputFilter.Status.REJECTED;
                Class<?> type = info.serialClass();
                if (type == null) return ObjectInputFilter.Status.UNDECIDED;
                String name = type.getName();
                boolean allowed = COMMON.contains(name) || (registry ? REGISTRY.contains(name) : type == Credential.class);
                return allowed ? ObjectInputFilter.Status.ALLOWED : ObjectInputFilter.Status.REJECTED;
            });
            return in.readObject();
        }
    }

    static byte[] encode(Object value) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(value); }
        if (bytes.size() > MAX_BYTES) throw new IOException("Vault exceeds the supported size.");
        return bytes.toByteArray();
    }
}
