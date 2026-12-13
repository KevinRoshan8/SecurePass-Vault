package storage;

import authentication.Session;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

/** SPV2: PBKDF2 parameters, random subkey salt and IV are authenticated as a single header. */
public final class VaultExporter {
    static final int MAGIC = 0x53505632;
    static final int HEADER = 4 + 4 + 16 + 16 + 12;

    static Cipher cipher(int mode, SecretKey vaultKey, byte[] subkeySalt, byte[] iv, byte[] header) throws Exception {
        // HKDF-SHA256 extract then expand (one block, L=32).
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(subkeySalt, "HmacSHA256"));
        byte[] ikm = vaultKey.getEncoded();
        byte[] prk;
        try { prk = mac.doFinal(ikm); } finally { Arrays.fill(ikm, (byte) 0); }
        byte[] key;
        try {
            mac.init(new SecretKeySpec(prk, "HmacSHA256"));
            key = mac.doFinal("SecurePass backup v2\1".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        } finally { Arrays.fill(prk, (byte) 0); }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            cipher.updateAAD(header);
            return cipher;
        } finally { Arrays.fill(key, (byte) 0); }
    }

    static void write(Session session, List<Credential> credentials, byte[] salt, int iterations, Path path) throws Exception {
        synchronized (session) {
            SecretKey key = session.getSessionKey();
            byte[] subkeySalt = EncryptionUtil.generateSalt();
            byte[] iv = EncryptionUtil.generateIv();
            byte[] header = java.nio.ByteBuffer.allocate(HEADER).putInt(MAGIC).putInt(iterations)
                    .put(salt).put(subkeySalt).put(iv).array();
            byte[] clear = SafeObjects.encode(new ArrayList<>(credentials));
            try {
                byte[] encrypted = cipher(Cipher.ENCRYPT_MODE, key, subkeySalt, iv, header).doFinal(clear);
                byte[] file = java.nio.ByteBuffer.allocate(header.length + encrypted.length).put(header).put(encrypted).array();
                if (file.length > SafeObjects.MAX_BYTES) throw new IOException("Backup exceeds size limit.");
                session.getSessionKey();
                FileManager.atomicWrite(path, file);
            } finally { Arrays.fill(clear, (byte) 0); }
        }
    }
}
