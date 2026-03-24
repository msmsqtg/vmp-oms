package com.vmp.oms.utils;

import org.apache.commons.codec.binary.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.*;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

public class Aes {
    private Cipher cipher;
    private SecretKey secretKey;
    private IvParameterSpec ivParameterSpec;

    private static Logger logger = LoggerFactory.getLogger(Aes.class);

    public Aes(){
        try{
            this.cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
//            String key = environment.getProperty("voteSystem.aesSecretKey");
            String key = "2aa4a3c11054b11a";
            this.secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "AES");
//            String iv = environment.getProperty("voteSystem.aesIV");
            String iv = "a4a55bbc3e14ss3a";
            this.ivParameterSpec = new IvParameterSpec(iv.getBytes(StandardCharsets.UTF_8));
        }catch (NoSuchPaddingException e){
            logger.error(e.getMessage());
        }catch (NoSuchAlgorithmException e){
            logger.error(e.getMessage());
        }
    }

    public Aes(String key, String iv){
        try{
            this.cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            this.secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "AES");
            this.ivParameterSpec = new IvParameterSpec(iv.getBytes(StandardCharsets.UTF_8));
        }catch (NoSuchPaddingException e){
            logger.error(e.getMessage());
        }catch (NoSuchAlgorithmException e){
            logger.error(e.getMessage());
        }
    }

    public String Encrypt(String content) {
        try{
            byte[] plaintext = content.getBytes(StandardCharsets.UTF_8);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivParameterSpec);
            byte[] ciphertext = cipher.doFinal(plaintext);
            String str = Base64.encodeBase64String(ciphertext);
            return str;
        } catch (IllegalBlockSizeException e){
            logger.error(e.getMessage());
            return e.getMessage();
        }catch (BadPaddingException e){
            logger.error(e.getMessage());
            return e.getMessage();
        } catch (InvalidAlgorithmParameterException e){
            logger.error(e.getMessage());
            return e.getMessage();
        }catch (InvalidKeyException e){
            logger.error(e.getMessage());
            return e.getMessage();
        }
    }

    public String Decrypt(String encrypted) {
        try{
            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivParameterSpec);
            byte[] original = cipher.doFinal(Base64.decodeBase64(encrypted));
            return new String(original,StandardCharsets.UTF_8);
        }catch (IllegalBlockSizeException e){
            logger.error(e.getMessage());
            return e.getMessage();
        } catch (BadPaddingException e){
            logger.error(e.getMessage());
            return e.getMessage();
        }catch (InvalidAlgorithmParameterException e){
            logger.error(e.getMessage());
            return e.getMessage();
        }catch (InvalidKeyException e){
            logger.error(e.getMessage());
            return e.getMessage();
        }
    }
}
