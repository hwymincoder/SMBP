package com.hwymin.core.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jasypt.encryption.pbe.PooledPBEStringEncryptor;
import org.jasypt.encryption.pbe.config.SimpleStringPBEConfig;

/**
 * @author Hà Văn Huy
 * @since 28/04/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EncryptionUtils {
    
    private static final String DES_ALGORITHM = "PBEWithMD5AndDES";
    private static final String TRIPLE_DES_ALGORITHM = "PBEWithMD5AndDES";
    private static final String MASTER_PASSWORD = EnvironmentUtils.getEnv("MASTER_PASSWORD");
    
    public static final PooledPBEStringEncryptor SIMPLE_ENCRYPTOR = createEncryptor(MASTER_PASSWORD, DES_ALGORITHM);
    public static final PooledPBEStringEncryptor ADVANCED_ENCRYPTOR = createEncryptor(MASTER_PASSWORD, TRIPLE_DES_ALGORITHM);
    
    /**
     * Encrypts the given plain text using the default encryptor {@value #DES_ALGORITHM}.
     *
     * @param plainText the text to encrypt
     * @return the encrypted text (base64 encoded)
     */
    public static String encrypt(String plainText) {
        return SIMPLE_ENCRYPTOR.encrypt(plainText);
    }
    
    /**
     * Decrypts the given encrypted text using the default encryptor {@value #DES_ALGORITHM}.
     *
     * @param encryptedText the encrypted text to decrypt (base64 encoded)
     * @return the decrypted plain text
     */
    public static String decrypt(String encryptedText) {
        return SIMPLE_ENCRYPTOR.decrypt(encryptedText);
    }
    
    /**
     * Encrypts the given plain text using the advanced encryptor {@value #TRIPLE_DES_ALGORITHM}.
     *
     * @param plainText the text to encrypt
     * @return the encrypted text (base64 encoded)
     */
    public static String encryptAdvanced(String plainText) {
        return ADVANCED_ENCRYPTOR.encrypt(plainText);
    }
    
    /**
     * Decrypts the given encrypted text using the advanced encryptor {@value #TRIPLE_DES_ALGORITHM}.
     *
     * @param encryptedText the encrypted text to decrypt (base64 encoded)
     * @return the decrypted plain text
     */
    public static String decryptAdvanced(String encryptedText) {
        return ADVANCED_ENCRYPTOR.decrypt(encryptedText);
    }
    
    /**
     * Creates a PooledPBEStringEncryptor with the specified algorithm.
     *
     * @param password  the password to use for encryption
     * @param algorithm the encryption algorithm (e.g., "PBEWithMD5AndDES")
     * @return a configured PooledPBEStringEncryptor
     */
    public static PooledPBEStringEncryptor createEncryptor(String password, String algorithm) {
        PooledPBEStringEncryptor encryptor = new PooledPBEStringEncryptor();
        SimpleStringPBEConfig config = new SimpleStringPBEConfig();
        config.setPassword(password);
        config.setAlgorithm(algorithm);
        config.setKeyObtentionIterations("1000");
        config.setPoolSize("1");
        config.setProviderName("SunJCE");
        config.setSaltGeneratorClassName("org.jasypt.salt.RandomSaltGenerator");
        config.setStringOutputType("base64");
        
        encryptor.setConfig(config);
        return encryptor;
    }
}
