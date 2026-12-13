package storage;

import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import utils.Constants;

/**
 * Cryptographic utility class providing AES-GCM encryption/decryption and PBKDF2 key derivation.
 */
public final class EncryptionUtil {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private EncryptionUtil() {
        // Prevent instantiation
    }

    /**
     * Generates a cryptographically secure random salt of standard length.
     */
    public static byte[] generateSalt() {
        byte[] salt = new byte[Constants.SALT_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        return salt;
    }

    /**
     * Generates a cryptographically secure random Initialization Vector (IV) for AES-GCM.
     */
    public static byte[] generateIv() {
        byte[] iv = new byte[Constants.GCM_IV_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(iv);
        return iv;
    }

    /**
     * Derives a 256-bit AES SecretKey from a password and salt using PBKDF2.
     */
    public static SecretKey deriveKey(String password, byte[] salt) throws Exception {
        return deriveKey(password, salt, Constants.PBKDF2_ITERATIONS);
    }

    public static SecretKey deriveKey(String password, byte[] salt, int iterations) throws Exception {
        char[] chars = password.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(chars, salt, iterations, 256);
        java.util.Arrays.fill(chars, '\0');
        try {
            SecretKey tmp = SecretKeyFactory.getInstance(Constants.KDF_ALGORITHM).generateSecret(spec);
            byte[] encoded = tmp.getEncoded();
            try { return new SecretKeySpec(encoded, Constants.KEY_ALGORITHM); }
            finally {
                java.util.Arrays.fill(encoded, (byte) 0);
                try { tmp.destroy(); } catch (javax.security.auth.DestroyFailedException ignored) { }
            }
        } finally { spec.clearPassword(); }
    }

    /**
     * Encrypts plaintext string using AES-GCM with the derived key and provided IV.
     */
    public static byte[] encrypt(String plaintext, SecretKey key, byte[] iv) throws Exception {
        return encrypt(plaintext,key,iv,null);
    }

    static byte[] encrypt(String plaintext, SecretKey key, byte[] iv, byte[] aad) throws Exception {
        try {
            Cipher cipher = Cipher.getInstance(Constants.CIPHER_ALGORITHM);
            GCMParameterSpec spec = new GCMParameterSpec(Constants.GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.ENCRYPT_MODE, key, spec);
            if (aad != null) cipher.updateAAD(aad);
            byte[] bytes = plaintext.getBytes(StandardCharsets.UTF_8);
            try { return cipher.doFinal(bytes); } finally { java.util.Arrays.fill(bytes, (byte) 0); }
        } catch (Exception e) {
            throw new Exception("Error during AES encryption", e);
        }
    }

    /**
     * Decrypts ciphertext byte array using AES-GCM with the derived key and IV.
     */
    public static String decrypt(byte[] ciphertext, SecretKey key, byte[] iv) throws Exception {
        return decrypt(ciphertext,key,iv,null);
    }

    static String decrypt(byte[] ciphertext, SecretKey key, byte[] iv, byte[] aad) throws Exception {
        try {
            Cipher cipher = Cipher.getInstance(Constants.CIPHER_ALGORITHM);
            GCMParameterSpec spec = new GCMParameterSpec(Constants.GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);
            if (aad != null) cipher.updateAAD(aad);
            byte[] decryptedBytes = cipher.doFinal(ciphertext);
            try { return new String(decryptedBytes, StandardCharsets.UTF_8); } finally { java.util.Arrays.fill(decryptedBytes, (byte) 0); }
        } catch (Exception e) {
            throw new Exception("Error during AES decryption: Make sure your master key is correct.", e);
        }
    }
}
