package storage;

import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;

public final class VaultImporter {
    static List<Credential> read(Path path, String password) throws Exception {
        byte[] data;
        try (InputStream input = Files.newInputStream(path)) { data = input.readNBytes(SafeObjects.MAX_BYTES + 1); }
        if (data.length > SafeObjects.MAX_BYTES || data.length < 4) throw new IOException("Invalid backup size.");
        ByteBuffer input = ByteBuffer.wrap(data);
        byte[] clear;
        if (input.getInt() == VaultExporter.MAGIC) {
            if (data.length < VaultExporter.HEADER + 16) throw new IOException("Incomplete backup.");
            int iterations = input.getInt();
            if (iterations != utils.Constants.PBKDF2_ITERATIONS && iterations != utils.Constants.CURRENT_ITERATIONS)
                throw new IOException("Unsupported backup parameters.");
            byte[] salt = new byte[16], subkeySalt = new byte[16], iv = new byte[12];
            input.get(salt).get(subkeySalt).get(iv);
            SecretKey key = EncryptionUtil.deriveKey(password, salt, iterations);
            clear = VaultExporter.cipher(Cipher.DECRYPT_MODE, key, subkeySalt, iv,
                    Arrays.copyOf(data, VaultExporter.HEADER)).doFinal(data, input.position(), input.remaining());
        } else {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(new ByteArrayInputStream(data), StandardCharsets.UTF_8))) {
                if (!"SPV_BACKUP_V1".equals(reader.readLine())) throw new IOException("Unsupported backup format.");
                reader.readLine(); // Legacy display name and verifier are not trusted; GCM authenticates the payload.
                byte[] salt = HexFormat.of().parseHex(reader.readLine());
                reader.readLine();
                byte[] iv = HexFormat.of().parseHex(reader.readLine());
                if (salt.length != 16 || iv.length != 12) throw new IOException("Invalid legacy header.");
                byte[] ciphertext = Base64.getDecoder().decode(reader.readLine());
                if (reader.readLine() != null) throw new IOException("Unexpected trailing backup data.");
                clear = Base64.getDecoder().decode(EncryptionUtil.decrypt(ciphertext, EncryptionUtil.deriveKey(password, salt), iv));
            }
        }
        try {
            Object root = SafeObjects.read(clear, false);
            if (!(root instanceof ArrayList<?> list)) throw new IOException("Invalid backup contents.");
            List<Credential> result = new ArrayList<>();
            for (Object value : list) {
                if (!(value instanceof Credential c)) throw new IOException("Invalid backup credential.");
                if (c.getId() == null) c.assignId(UUID.randomUUID());
                result.add(c);
            }
            VaultManager.validateList(result);
            return result;
        } finally { Arrays.fill(clear, (byte) 0); }
    }
}
