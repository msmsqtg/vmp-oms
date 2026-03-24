package com.vmp.oms.utils;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class AesCryptoUtil {
    /**
     * Decrypts a Base64-encoded AES-CBC encrypted string when the IV is *fixed*
     * and provided separately. This matches the *initial* Go function structure
     * where IV comes from config.
     *
     * @param base64EncryptedData The Base64-encoded string containing only the ciphertext.
     * @param keyString The AES secret key as a string.
     * @param ivString The Initialization Vector (IV) as a string (must be 16 bytes).
     * @return The decrypted plaintext string.
     * @throws Exception If decryption fails.
     */
    public static String decryptAesCbcFixedIV(String base64EncryptedData, String keyString, String ivString) throws Exception {
        byte[] decodedBytes = Base64.getDecoder().decode(base64EncryptedData);

        byte[] keyBytes = keyString.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length != 16 && keyBytes.length != 24 && keyBytes.length != 32) {
            throw new IllegalArgumentException("Invalid AES key length. Must be 16, 24, or 32 bytes.");
        }
        SecretKeySpec secretKeySpec = new SecretKeySpec(keyBytes, "AES");

        byte[] ivBytes = ivString.getBytes(StandardCharsets.UTF_8);
        if (ivBytes.length != 16) { // IV must be 16 bytes for AES
            throw new IllegalArgumentException("Invalid IV length. Must be 16 bytes for AES.");
        }
        IvParameterSpec ivParameterSpec = new IvParameterSpec(ivBytes);

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivParameterSpec);

        byte[] decryptedBytes = cipher.doFinal(decodedBytes);

        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }

    /**
     * Encrypts a plaintext string using AES in CBC mode with a fixed key and IV,
     * then Base64 encodes the result.
     * This method corresponds to the `decryptAesCbcFixedIV` method for decryption.
     *
     * @param plaintext The string to be encrypted.
     * @param keyString The AES secret key as a string (e.g., 16, 24, or 32 bytes).
     * @param ivString The Initialization Vector (IV) as a string (must be 16 bytes).
     * @return The Base64-encoded encrypted string.
     * @throws Exception If encryption fails (e.g., invalid key, IV length).
     */
    public static String encryptAesCbcFixedIV(String plaintext, String keyString, String ivString) throws Exception {
        // 1. Convert key and IV strings to byte arrays and validate lengths
        byte[] keyBytes = keyString.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length != 16 && keyBytes.length != 24 && keyBytes.length != 32) {
            throw new IllegalArgumentException("Invalid AES key length. Must be 16, 24, or 32 bytes.");
        }
        SecretKeySpec secretKeySpec = new SecretKeySpec(keyBytes, "AES");

        byte[] ivBytes = ivString.getBytes(StandardCharsets.UTF_8);
        if (ivBytes.length != 16) { // IV must be 16 bytes for AES
            throw new IllegalArgumentException("Invalid IV length. Must be 16 bytes for AES.");
        }
        IvParameterSpec ivParameterSpec = new IvParameterSpec(ivBytes);

        // 2. Get Cipher instance for AES in CBC mode with PKCS5 padding
        // PKCS5Padding in Java is equivalent to PKCS7 padding for AES block size (16 bytes).
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");

        // 3. Initialize the Cipher for encryption mode
        cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivParameterSpec);

        // 4. Encrypt the plaintext
        byte[] encryptedBytes = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        // 5. Base64 encode the result
        return Base64.getEncoder().encodeToString(encryptedBytes);
    }
}
