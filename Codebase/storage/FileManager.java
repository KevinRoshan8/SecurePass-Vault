package storage;

import authentication.User;
import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import static java.nio.file.StandardOpenOption.*;
import utils.Constants;

/** Optimistic snapshots prevent a stale read/modify/write from replacing a newer registry. */
public final class FileManager {
    private static final Path FILE = Path.of(Constants.VAULT_FILE).toAbsolutePath();
    private static final class Snapshot extends HashMap<String,User> {
        byte[] revision;
    }

    static byte[] digest(byte[] bytes) {
        try { return MessageDigest.getInstance("SHA-256").digest(bytes); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }

    private static byte[] readExisting() throws IOException {
        try (InputStream in = Files.newInputStream(FILE)) {
            byte[] data = in.readNBytes(SafeObjects.MAX_BYTES + 1);
            if (data.length > SafeObjects.MAX_BYTES) throw new IOException("Vault too large.");
            return data;
        } catch (NoSuchFileException e) {
            if (Files.isSymbolicLink(FILE)) throw e;
            return null;
        }
    }

    public static Map<String,User> loadUserRegistry() {
        try {
            Snapshot snapshot = new Snapshot();
            byte[] data = readExisting();
            if (data == null) return snapshot;
            Object root = SafeObjects.read(data, true);
            if (!(root instanceof HashMap<?,?> map)) throw new IOException("Invalid registry.");
            for (var entry : map.entrySet()) {
                if (!(entry.getKey() instanceof String key) || !(entry.getValue() instanceof User u)
                        || u.getUsername() == null || !u.getUsername().strip().equalsIgnoreCase(key)
                        || u.getSalt().length != 16 || !u.validVerifier())
                    throw new IOException("Invalid user record.");
                for (var record : u.getCredentials()) {
                    if (record == null || record.getIv().length != 12 || record.getEncryptedPassword().length < 16)
                        throw new IOException("Invalid encrypted record.");
                }
                for (var log : u.getActivityLogs()) {
                    if (log == null || log.getTimestamp() == null || log.getCategory() == null || log.getAction() == null)
                        throw new IOException("Invalid audit record.");
                }
                if (snapshot.put(u.getUsername().strip().toLowerCase(Locale.ROOT), u) != null)
                    throw new IOException("Ambiguous usernames.");
            }
            snapshot.revision = digest(data);
            return snapshot;
        } catch (Exception e) {
            throw new IllegalStateException("Vault unreadable. Keep the original file and recover from a known-good backup.", e);
        }
    }

    public static synchronized void saveUserRegistry(Map<String,User> registry) throws IOException {
        if (!(registry instanceof Snapshot snapshot)) throw new IOException("Reload the vault before saving.");
        Files.createDirectories(FILE.getParent());
        try (FileChannel channel = FileChannel.open(FILE.resolveSibling(FILE.getFileName() + ".lock"), CREATE, WRITE);
             var lock = channel.lock()) {
            byte[] old = readExisting();
            if (!Arrays.equals(snapshot.revision, old == null ? null : digest(old)))
                throw new IOException("Vault changed elsewhere. Reopen it before retrying.");
            byte[] data = SafeObjects.encode(new HashMap<>(registry));
            // Check the reader's resource limits before publishing the new file.
            try { SafeObjects.read(data, true); }
            catch (ClassNotFoundException e) { throw new IOException(e); }
            atomicWrite(FILE, data);
            snapshot.revision = digest(data);
        }
    }

    static void atomicWrite(Path path, byte[] data) throws IOException {
        path = path.toAbsolutePath();
        Files.createDirectories(path.getParent());
        Path tmp = Files.createTempFile(path.getParent(), ".spv-", ".tmp");
        try {
            var posix = Files.getFileAttributeView(tmp, java.nio.file.attribute.PosixFileAttributeView.class);
            if (posix != null) posix.setPermissions(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
            var acl = Files.getFileAttributeView(tmp, java.nio.file.attribute.AclFileAttributeView.class);
            if (acl != null) {
                var owner = Files.getOwner(tmp);
                acl.setAcl(List.of(java.nio.file.attribute.AclEntry.newBuilder()
                        .setType(java.nio.file.attribute.AclEntryType.ALLOW).setPrincipal(owner)
                        .setPermissions(EnumSet.allOf(java.nio.file.attribute.AclEntryPermission.class)).build()));
            }
            try (FileOutputStream out = new FileOutputStream(tmp.toFile())) {
                out.write(data);
                out.getFD().sync();
            }
            Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }
}
