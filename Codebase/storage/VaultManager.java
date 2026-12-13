package storage;

import authentication.Session;
import authentication.User;
import models.CredentialRecord;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

/** All operations are serialized with session invalidation. Publish memory state only after durable commit. */
public final class VaultManager {
    private final Session session;
    private final String userKey;
    private List<Credential> credentials = List.of();
    private byte[] revision;

    public VaultManager(Session session) {
        this.session = session;
        this.userKey = session.getUsername().strip().toLowerCase(Locale.ROOT);
        synchronized (session) {
            session.getSessionKey();
            User user = FileManager.loadUserRegistry().get(userKey);
            if (user == null) throw new IllegalStateException("Account unavailable.");
            List<Credential> loaded = new ArrayList<>();
            try {
                for (CredentialRecord record : user.getCredentials()) {
                    String plain = EncryptionUtil.decrypt(record.getEncryptedPassword(), session.getSessionKey(), record.getIv(), aad(record.getId()));
                    Credential credential;
                    if (record.getId() == null) {
                        credential = new Credential(record.getWebsite(), record.getUsername(), plain, record.getCategory(),
                                record.getCreatedDate(), record.getModifiedDate());
                        credential.assignId(UUID.nameUUIDFromBytes(record.getIv()));
                    } else {
                        byte[] bytes = Base64.getDecoder().decode(plain);
                        try { credential = (Credential) SafeObjects.read(bytes, false); }
                        finally { Arrays.fill(bytes, (byte) 0); }
                        if (!record.getId().equals(credential.getId()) || record.getWebsite() != null)
                            throw new IOException("Invalid credential identity.");
                    }
                    loaded.add(credential);
                }
                validateList(loaded);
                revision = fingerprint(user);
            } catch (Exception e) {
                throw new IllegalStateException("Cannot verify every credential. Original vault preserved; recover from backup.", e);
            }
            credentials = List.copyOf(loaded);
            session.onLock(() -> {
                credentials.forEach(Credential::clearSecret);
                credentials = List.of();
            });
        }
    }

    static void validateList(List<Credential> entries) throws IOException {
        Set<UUID> ids = new HashSet<>();
        for (Credential c : entries) {
            if (c == null || c.getId() == null || !ids.add(c.getId()) || c.getWebsite() == null
                    || c.getWebsite().isBlank() || c.getUsername() == null || c.getPassword() == null
                    || c.getPassword().isEmpty()) throw new IOException("Invalid or duplicate credential record.");
        }
    }

    private byte[] aad(UUID id) {
        return id == null ? null : ("SecurePass/record/v2:" + userKey + ":" + id)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private static byte[] fingerprint(User user) throws IOException {
        return FileManager.digest(SafeObjects.encode(new ArrayList<>(user.getCredentials())));
    }

    private void commit(List<Credential> next) throws IOException {
        session.getSessionKey();
        validateList(next);
        Map<String,User> registry = FileManager.loadUserRegistry();
        User user = registry.get(userKey);
        if (user == null || !Arrays.equals(revision, fingerprint(user)))
            throw new IOException("Vault changed elsewhere. Lock and reopen before retrying.");
        List<CredentialRecord> records = new ArrayList<>();
        for (Credential c : next) {
            byte[] bytes = SafeObjects.encode(c);
            try {
                byte[] iv = EncryptionUtil.generateIv();
                byte[] ciphertext = EncryptionUtil.encrypt(Base64.getEncoder().encodeToString(bytes), session.getSessionKey(), iv, aad(c.getId()));
                CredentialRecord record = new CredentialRecord(null, null, ciphertext, iv, null, null, null);
                record.setId(c.getId());
                records.add(record);
            } catch (Exception e) { throw new IOException("Cannot encrypt vault.", e); }
            finally { Arrays.fill(bytes, (byte) 0); }
        }
        user.setCredentials(records);
        byte[] newRevision = fingerprint(user);
        session.getSessionKey();
        FileManager.saveUserRegistry(registry);
        Set<Credential> retained = Collections.newSetFromMap(new IdentityHashMap<>());
        retained.addAll(next);
        for (Credential previous : credentials) if (!retained.contains(previous)) previous.clearSecret();
        credentials = List.copyOf(next);
        revision = newRevision;
    }

    public List<Credential> getCredentials() {
        synchronized (session) { session.getSessionKey(); return new ArrayList<>(credentials); }
    }

    public void addCredential(Credential credential) throws IOException {
        synchronized (session) {
            List<Credential> next = getCredentials();
            next.add(credential);
            commit(next);
        }
    }

    private int indexOf(UUID id) {
        for (int i = 0; i < credentials.size(); i++) if (credentials.get(i).getId().equals(id)) return i;
        throw new IllegalArgumentException("Credential no longer exists.");
    }

    public void updateCredential(UUID id, String password, String category) throws IOException {
        synchronized (session) {
            List<Credential> next = getCredentials();
            int index = indexOf(id);
            Credential old = next.get(index);
            Credential updated = new Credential(old.getWebsite(), old.getUsername(), password, category,
                    old.getCreatedDate(), LocalDateTime.now());
            updated.assignId(id);
            next.set(index, updated);
            commit(next);
        }
    }

    public void deleteCredential(UUID id) throws IOException {
        synchronized (session) {
            List<Credential> next = getCredentials();
            next.remove(indexOf(id));
            commit(next);
        }
    }

    public List<Credential> searchCredentials(String query) {
        String q = Objects.toString(query, "").strip().toLowerCase(Locale.ROOT);
        return getCredentials().stream().filter(c -> c.getWebsite().toLowerCase(Locale.ROOT).contains(q)
                || c.getUsername().toLowerCase(Locale.ROOT).contains(q)
                || Objects.toString(c.getCategory(), "").toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    public void restoreCredentials(List<Credential> replacement) throws IOException {
        synchronized (session) { commit(List.copyOf(replacement)); }
    }
}
