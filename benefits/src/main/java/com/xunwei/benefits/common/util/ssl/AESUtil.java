package com.xunwei.benefits.common.util.ssl;

import com.alibaba.fastjson2.JSONObject;
import com.xunwei.benefits.common.util.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.codec.digest.DigestUtils;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.security.Key;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class AESUtil {
	
	private static final String AESTYPE ="AES/ECB/PKCS5Padding"; 
	 
    public static String encrypt(String keyStr, String plainText) { 
        byte[] encrypt = null; 
        try{ 
            Key key = generateKey(keyStr); 
            Cipher cipher = Cipher.getInstance(AESTYPE); 
            cipher.init(Cipher.ENCRYPT_MODE, key); 
            encrypt = cipher.doFinal(plainText.getBytes());     
        }catch(Exception e){ 
            log.error("AES加密失败", e);
            return null;
        }
        return new String(Base64.encodeBase64(encrypt)); 
    } 
    
    public static String decrypt(String keyStr, String encryptData) {
        byte[] decrypt = null; 
        try{ 
            Key key = generateKey(keyStr); 
            Cipher cipher = Cipher.getInstance(AESTYPE); 
            cipher.init(Cipher.DECRYPT_MODE, key); 
            decrypt = cipher.doFinal(Base64.decodeBase64(encryptData)); 
        }catch(Exception e){
			log.error("AES解密失败", e);
            return null;
        } 
        return new String(decrypt).trim(); 
    } 
    public static String md5Key(String key){
        String original = DigestUtils.md5Hex(key);
        return original == null ? null : original.substring(8, 24).toUpperCase();
    }
    //解密demo
   public static void main(String[] args) {
       /*
       String keyString="YJF537flz6%$QY13";
       String dataString="DzQYG/wVVmav9iYUjWK3yg==";
       String keyUpper=md5Key(keyString);
       System.out.println(keyUpper);
       String tel=decrypt(keyUpper,dataString);
       System.out.println(tel);
       */

	   try {
	   	   //for(int i=3;i < 35;i++){
	   	   	   //String date = DateUtils.format2YYYY_MM_DD(DateUtils.calendarReckon_DAY(i));
		       String date = "2024-02-28";
			   String encstr = encryptEasy("Cn9cukfwrw9yPvq4","2986_"+date);
			   System.out.println(encstr+"     "+date);
			   encstr = "265071A6C8C613AE58AAB68183A1D15D";
			   String decstr = decryptEasy("Cn9cukfwrw9yPvq4",encstr);
			   System.out.println(decstr);
		   //}

	   } catch (Exception e) {
		   e.printStackTrace();
	   }

   }
 
    private static Key generateKey(String key)throws Exception{ 
        try{            
            SecretKeySpec keySpec = new SecretKeySpec(key.getBytes(), "AES"); 
            return keySpec; 
        }catch(Exception e){ 
            throw e;
        } 
 
    }
    
	private static final String KEY_AES = "AES";
	private static final String CHARSET = "UTF-8";
    
	//加密
	public static String encryptEasy(String key,String src) {
		if (key == null || key.length() != 16) {
			return null;
		}
		try {
			byte[] raw = key.getBytes();
			SecretKeySpec skeySpec = new SecretKeySpec(raw, KEY_AES);
			Cipher cipher = Cipher.getInstance(KEY_AES);
			cipher.init(Cipher.ENCRYPT_MODE, skeySpec);
			byte[] encrypted = cipher.doFinal(src.getBytes(CHARSET));
			return byte2hex(encrypted);
			
		} catch (Exception e) {
			return null;
		}
	}
	
	//解密
	public static String decryptEasy(String key,String src){
		if (key == null || key.length() != 16) {
			return null;
		}
		try {
			
			byte[] raw = key.getBytes();
			SecretKeySpec skeySpec = new SecretKeySpec(raw, KEY_AES);
			Cipher cipher = Cipher.getInstance(KEY_AES);
			cipher.init(Cipher.DECRYPT_MODE, skeySpec);
			byte[] encrypted = hex2byte(src);
			byte[] original = cipher.doFinal(encrypted);
			return new String(original,CHARSET);
		} catch (Exception e) {
			return null;
		}
	}

	public static byte[] hex2byte(String strhex) {
		if (strhex == null) {
			return null;
		}
		int l = strhex.length();
		if (l % 2 == 1) {
			return null;
		}
		byte[] b = new byte[l / 2];
		for (int i = 0; i != l / 2; i++) {
			b[i] = (byte) Integer.parseInt(strhex.substring(i * 2, i * 2 + 2), 16);
		}
		return b;
	}

	public static String byte2hex(byte[] b) {
		String hs = "";
		String stmp = "";
		for (int n = 0; n < b.length; n++) {
			stmp = (Integer.toHexString(b[n] & 0XFF));
			if (stmp.length() == 1) {
				hs = hs + "0" + stmp;
			} else {
				hs = hs + stmp;
			}
		}
		return hs.toUpperCase();
	}



    private static byte[] Decrypt(byte[] text, byte[] key) throws Exception {
        SecretKeySpec aesKey = new SecretKeySpec(key, "AES");

        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, aesKey);
        return cipher.doFinal(text);
    }
}
