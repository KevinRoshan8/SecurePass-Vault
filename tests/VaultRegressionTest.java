import authentication.*;
import storage.*;
import models.CredentialRecord;
import breach.*;
import org.junit.*;
import static org.junit.Assert.*;

import javax.crypto.SecretKey;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

public class VaultRegressionTest {
    private static Path dir, file;
    private String password;
    private Session session;
    private VaultManager vault;
    @BeforeClass public static void isolate() throws Exception {
        dir = Files.createTempDirectory(Path.of(".").toAbsolutePath(), "synthetic-");
        file = dir.resolve("test-vault.dat");
        System.setProperty("vault.file", file.toString());
        System.setProperty("vault.network", "false");
    }
    @Before public void setup() throws Exception {
        Files.deleteIfExists(file);
        password = "T!" + UUID.randomUUID() + "9a";
    }
    @After public void close() { if (session != null) session.invalidate(); }
    private void open() throws Exception {
        assertTrue(AuthenticationManager.register("Sandbox",password));
        session = AuthenticationManager.login("sandbox",password);
        vault = new VaultManager(session);
    }
    private Credential sample() {
        var now = LocalDateTime.now();
        return new Credential("example.invalid","synthetic",password,"Test",now,now);
    }
    private byte[] serialize(Object object) throws Exception {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(buf)) { out.writeObject(object); }
        return buf.toByteArray();
    }
    @Test public void authenticationAndSeparation() throws Exception {
        open();
        assertNotNull(AuthenticationManager.login(" SANDBOX ", password));
        assertNull(AuthenticationManager.login("Sandbox", password+"x"));
        assertFalse(AuthenticationManager.register("SANDBOX",password));
        User user = FileManager.loadUserRegistry().get("sandbox");
        assertFalse(Arrays.equals(user.authSalt(),user.getSalt()));
        assertFalse(user.getPasswordHash().equals(HexFormat.of().formatHex(session.getSessionKey().getEncoded())));
        assertThrows(IllegalArgumentException.class, () -> AuthenticationManager.register("x",password));
        assertThrows(IllegalArgumentException.class, () -> AuthenticationManager.register("newuser","short"));
    }
    @Test public void rateLimit() throws Exception {
        AuthenticationManager.register("SlowLogin", password);
        for (int i=0;i<5;i++) assertNull(AuthenticationManager.login("slowlogin", password+"x"));
        assertThrows(IllegalStateException.class, () -> AuthenticationManager.login("slowlogin",password));
    }
    @Test public void legacyMigrationAndBackup() throws Exception {
        byte[] salt = EncryptionUtil.generateSalt(), iv = EncryptionUtil.generateIv();
        SecretKey key = EncryptionUtil.deriveKey(password,salt);
        String hash = AuthenticationManager.hashPassword(password,salt);
        User legacy = new User("Legacy",hash,salt);
        Credential c = sample();
        legacy.getCredentials().add(new CredentialRecord(c.getWebsite(),c.getUsername(),
                EncryptionUtil.encrypt(c.getPassword(),key,iv),iv,c.getCategory(),c.getCreatedDate(),c.getModifiedDate()));
        var registry = new HashMap<String,User>();
        registry.put("legacy",legacy);
        Files.write(file,serialize(registry));
        session = AuthenticationManager.login("Legacy",password);
        assertArrayEquals(key.getEncoded(),session.getSessionKey().getEncoded());
        assertFalse(FileManager.loadUserRegistry().get("legacy").legacy());
        vault = new VaultManager(session);
        assertEquals(password,vault.getCredentials().getFirst().getPassword());
        byte[] backupIv = EncryptionUtil.generateIv();
        byte[] payload = EncryptionUtil.encrypt(Base64.getEncoder().encodeToString(serialize(new ArrayList<>(List.of(c)))),key,backupIv);
        Path backup = dir.resolve("legacy.spv");
        Files.write(backup,List.of("SPV_BACKUP_V1","Legacy",HexFormat.of().formatHex(salt),hash,
                HexFormat.of().formatHex(backupIv),Base64.getEncoder().encodeToString(payload)));
        assertEquals(password,BackupManager.importVault(backup.toString(),password).getFirst().getPassword());
    }
    @Test public void corruptRegistryPreserved() throws Exception {
        byte[] broken = {1,2,3};
        Files.write(file,broken);
        assertThrows(IllegalStateException.class, () -> AuthenticationManager.register("Sandbox",password));
        assertArrayEquals(broken,Files.readAllBytes(file));
    }
    @Test public void unexpectedTypesRejected() throws Exception {
        Files.write(file,serialize(new java.util.Date()));
        assertThrows(IllegalStateException.class, FileManager::loadUserRegistry);
    }
    @Test public void decryptionFailureIsNotAnEmptyVault() throws Exception {
        open();
        vault.addCredential(sample());
        var registry = FileManager.loadUserRegistry();
        registry.get("sandbox").getCredentials().getFirst().getEncryptedPassword()[0] ^= 1;
        FileManager.saveUserRegistry(registry);
        byte[] broken = Files.readAllBytes(file);
        assertThrows(IllegalStateException.class, () -> new VaultManager(session));
        assertThrows(IOException.class, () -> vault.addCredential(sample()));
        assertArrayEquals(broken,Files.readAllBytes(file));
    }
    @Test public void conflictRollsBackMemoryAndDisk() throws Exception {
        open();
        VaultManager stale = new VaultManager(session);
        vault.addCredential(sample());
        assertThrows(IOException.class, () -> stale.addCredential(sample()));
        assertTrue(stale.getCredentials().isEmpty());
        var older = FileManager.loadUserRegistry();
        var latest = FileManager.loadUserRegistry();
        latest.get("sandbox").getActivityLogs().add(new models.ActivityLogEntry(models.ActivityLogEntry.Category.VAULT,"Test",""));
        FileManager.saveUserRegistry(latest);
        assertThrows(IOException.class, () -> FileManager.saveUserRegistry(older));
        assertEquals(1,new VaultManager(session).getCredentials().size());
    }
    @Test public void interruptedTemporaryWriteIgnored() throws Exception {
        open();
        vault.addCredential(sample());
        Files.write(dir.resolve(".spv-interrupted.tmp"),new byte[]{1,2});
        assertEquals(1,new VaultManager(session).getCredentials().size());
    }
    @Test public void duplicateLookingRecordsHaveIndependentIdentity() throws Exception {
        open();
        Credential first = sample(), second = sample();
        vault.addCredential(first);
        vault.addCredential(second);
        vault.updateCredential(second.getId(),password+"2","Work");
        assertEquals(password,vault.getCredentials().getFirst().getPassword());
        assertEquals(second.getCreatedDate(),vault.getCredentials().getLast().getCreatedDate());
        assertEquals(1,vault.searchCredentials("work").size());
        vault.deleteCredential(first.getId());
        assertEquals(second.getId(),new VaultManager(session).getCredentials().getFirst().getId());
        assertFalse(new String(Files.readAllBytes(file),StandardCharsets.ISO_8859_1).contains("example.invalid"));
    }
    @Test public void logoutDeniesOldReferences() throws Exception {
        open();
        session.invalidate();
        assertThrows(IllegalStateException.class,vault::getCredentials);
        assertThrows(IllegalStateException.class, () -> vault.addCredential(sample()));
    }
    @Test public void expiryLocksEvenBeforeUiTimer() throws Exception {
        open();
        var clock = Session.class.getDeclaredField("lastActivity");
        clock.setAccessible(true);
        clock.setLong(session,System.nanoTime() - java.time.Duration.ofHours(5).toNanos());
        assertThrows(IllegalStateException.class,vault::getCredentials);
        assertFalse(session.isValid());
    }
    @Test public void cryptoBoundariesAndTampering() throws Exception {
        SecretKey key = EncryptionUtil.deriveKey(password,EncryptionUtil.generateSalt());
        SecretKey wrong = EncryptionUtil.deriveKey(password,EncryptionUtil.generateSalt());
        Set<String> ivs = new HashSet<>();
        for (String content : List.of("","🌱हिन्दी","文".repeat(65536))) {
            byte[] iv = EncryptionUtil.generateIv();
            assertTrue(ivs.add(HexFormat.of().formatHex(iv)));
            byte[] data = EncryptionUtil.encrypt(content,key,iv);
            assertEquals(content,EncryptionUtil.decrypt(data,key,iv));
            assertThrows(Exception.class, () -> EncryptionUtil.decrypt(data,wrong,iv));
            data[0] ^= 1;
            assertThrows(Exception.class, () -> EncryptionUtil.decrypt(data,key,iv));
        }
    }
    @Test public void backupRoundTripAndTampering() throws Exception {
        open();
        Credential c = sample();
        vault.addCredential(c);
        User user = FileManager.loadUserRegistry().get("sandbox");
        Path backup = dir.resolve("export.spv");
        BackupManager.exportVault(session,vault.getCredentials(),user.getSalt(),user.encryptionIterations(),backup.toString());
        assertThrows(Exception.class, () -> BackupManager.importVault(backup.toString(),password+"x"));
        vault.restoreCredentials(BackupManager.importVault(backup.toString(),password));
        assertEquals(c.getId(),vault.getCredentials().getFirst().getId());
        byte[] bytes = Files.readAllBytes(backup);
        bytes[bytes.length-1] ^= 1;
        Files.write(backup,bytes);
        assertThrows(Exception.class, () -> BackupManager.importVault(backup.toString(),password));
        assertEquals(password,vault.getCredentials().getFirst().getPassword());
    }
    @Test public void breachStatuses() {
        String suffix = SHA1Hasher.hash(password).substring(5);
        for (int count : List.of(0,3)) {
            HibpClient client = new HibpClient() {
                public List<String> getHashSuffixes(String prefix) {
                    assertEquals(SHA1Hasher.hash(password).substring(0,5),prefix);
                    return List.of(suffix+":"+count);
                }
            };
            assertEquals(count>0,new BreachChecker(client).checkPassword(password).isBreached());
        }
        assertEquals("UNKNOWN",new BreachChecker().checkPassword(password).getRiskLevel());
    }
    @Test public void generatorAnalysisSimilarityAndDashboard() {
        var composer = new generator.PasswordComposer();
        assertEquals(20,composer.compose(20,List.of()).length());
        assertTrue(new analyzer.PasswordAnalyzer().analyze("Ab1!".repeat(9)).getScore()<60);
        var dashboard = new dashboard.Dashboard();
        assertEquals(0,dashboard.compileData(List.of()).getTotalCredentials());
        var data = dashboard.compileData(List.of(sample(),sample()));
        assertEquals(1,data.getSimilarityResults().size());
        assertEquals(100,data.getSimilarityResults().getFirst().getSimilarityPercentage(),0);
        assertTrue(data.getRecommendations().stream().anyMatch(s -> s.contains("unverified")));
        assertEquals(1, similarity.PasswordSimilarityDetector.calculateLevenshteinDistance("abc","adc"));
    }
    @Test public void deniedAtomicReplacementPreservesOriginal() throws Exception {
        org.junit.Assume.assumeTrue(System.getProperty("os.name").startsWith("Windows"));
        open();
        byte[] before = Files.readAllBytes(file);
        try (var held = java.nio.channels.FileChannel.open(file, StandardOpenOption.READ,
                com.sun.nio.file.ExtendedOpenOption.NOSHARE_DELETE)) {
            assertThrows(IOException.class, () -> vault.addCredential(sample()));
        }
        assertArrayEquals(before, Files.readAllBytes(file));
        assertTrue(vault.getCredentials().isEmpty());
    }

    @Test public void separateProcessCannotLoseAnUpdate() throws Exception {
        open();
        var stale = FileManager.loadUserRegistry();
        String executable = Path.of(System.getProperty("java.home"), "bin", "java.exe").toString();
        Process child = new ProcessBuilder(executable, "-Dvault.file="+file, "-cp", System.getProperty("java.class.path"),
                VaultRegressionTest.class.getName(), "write-audit", file.toString()).inheritIO().start();
        assertTrue(child.waitFor(30, java.util.concurrent.TimeUnit.SECONDS));
        assertEquals(0,child.exitValue());
        assertThrows(IOException.class, () -> FileManager.saveUserRegistry(stale));
        assertEquals("Child write",FileManager.loadUserRegistry().get("sandbox").getActivityLogs().getFirst().getAction());
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2 || !args[0].equals("write-audit") ||
                !Path.of(args[1]).getParent().getFileName().toString().startsWith("synthetic-"))
            throw new IllegalArgumentException("Synthetic test directory required.");
        var registry = FileManager.loadUserRegistry();
        registry.get("sandbox").getActivityLogs().add(new models.ActivityLogEntry(models.ActivityLogEntry.Category.VAULT,"Child write",""));
        FileManager.saveUserRegistry(registry);
    }

    @Test public void authenticatedIdentityCannotBeDowngraded() throws Exception {
        open();
        vault.addCredential(sample());
        var registry = FileManager.loadUserRegistry();
        CredentialRecord record = registry.get("sandbox").getCredentials().getFirst();
        record.setId(null);
        record.setWebsite("example.invalid");
        FileManager.saveUserRegistry(registry);
        assertThrows(IllegalStateException.class, () -> new VaultManager(session));
    }

    @Test public void invalidatedCredentialDropsPasswordReference() throws Exception {
        open();
        vault.addCredential(sample());
        Credential held = vault.getCredentials().getFirst();
        session.invalidate();
        assertNull(held.getPassword());
    }

    @Test public void constrainedGeneratorUsesOnlySelectedGroups() {
        String result = new generator.PasswordComposer().random(24,List.of("ABC","012"));
        assertTrue(result.matches("[ABC012]{24}"));
        assertTrue(result.matches(".*[ABC].*"));
        assertTrue(result.matches(".*[012].*"));
    }

    @Test public void packagedResources() {
        for (String name : List.of("/resources/vault.css","/assets/logo.png","/resources/common_passwords.txt","/resources/english_words.txt"))
            assertNotNull(VaultManager.class.getResource(name));
    }
}
