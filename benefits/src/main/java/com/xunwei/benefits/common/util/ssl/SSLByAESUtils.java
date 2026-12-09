package com.xunwei.benefits.common.util.ssl;

import org.apache.commons.codec.binary.Base64;
import org.apache.commons.codec.binary.Hex;
import org.apache.commons.lang3.StringUtils;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.UUID;

/**
 * 
 * 加密签名工具类
 * <功能详细描述>
 * 
 * @author  Hui
 * @version  [版本号, 2016年5月18日]
 * @see  [相关类/方法]
 * @since  [产品/模块版本]
 */
public class SSLByAESUtils {
	private static final String ENCODING = "UTF-8";

	/**
	 * 默认加密模式ECB模式
	 */
	private static final String AES_ECB_PKCS5Padding = "AES/ECB/PKCS5Padding";

	/**
	 * AES/CBC/PKCS5Padding加密模式
	 */
    private static final String AES_CBC_PKCS5Padding = "AES/CBC/PKCS5Padding";
    
    /**
     * 默认向量
     */
    private static final String IV = "1234567890123456";
	
    /**
     * 密钥类型AES
     */
	private static final String KEY_ALGORITHM_AES = "AES";
	
	/**
	 * RSA签名方式
	 */
	private static final String  SIGN_ALGORITHMS = "SHA1WithRSA";
	
	/**
	 * 随机生成AES密钥
	 * <功能详细描述>
	 * @return
	 * @see [类、类#方法、类#成员]
	 */
	public static String generatorAESPassword() {
		String guid =  UUID.randomUUID().toString().replace("-", "").toUpperCase();
		return guid.substring(0, 16);
	}
	
	/**
	 * 获取密钥，通过伪随机数方式获取
	 *
	 * @param password
	 *            加密密码
	 * @return
	 * @throws NoSuchAlgorithmException
	 */
	private static SecretKeySpec getKey2(String password)
			throws NoSuchAlgorithmException {
		// 密钥加密器生成器
		KeyGenerator kgen = KeyGenerator.getInstance(KEY_ALGORITHM_AES);
		SecureRandom random = SecureRandom.getInstance("SHA1PRNG");// 需要自己手动设置
		random.setSeed(password.getBytes());
		kgen.init(128, random);
		//kgen.init(128, new SecureRandom(password.getBytes()));
		
		// 创建加密器
		SecretKey secretKey = kgen.generateKey();
		byte[] enCodeFormat = secretKey.getEncoded();

		SecretKeySpec key = new SecretKeySpec(enCodeFormat, KEY_ALGORITHM_AES);
		System.out.println(Base64.encodeBase64String(key.getEncoded()));
		return key;
	}
	
	/**
	 * 获取加密密钥
	 * 把密钥转换成字节数组然后塞到定长数组
	 * @param strKey
	 * @return
	 * @throws Exception
	 * @see [类、类#方法、类#成员]
	 */
	 private static SecretKeySpec getKey(String strKey) throws Exception {
	        byte[] arrBTmp = strKey.getBytes();
	        byte[] arrB = new byte[16]; // 创建一个空的16位字节数组（默认值为0）

	        for (int i = 0; i < arrBTmp.length && i < arrB.length; i++) {
	            arrB[i] = arrBTmp[i];
	        }
	        SecretKeySpec skeySpec = new SecretKeySpec(arrB, KEY_ALGORITHM_AES);
	        return skeySpec;
	    }
	 
	 /**
	  * 获取加密密钥，密钥hex编码
	  * <功能详细描述>
	  * @param strKey
	  * @return
	  * @throws Exception
	  * @see [类、类#方法、类#成员]
	  */
	 private static SecretKeySpec getKeyHex(String strKey) throws Exception {
	        byte[] arrBTmp = Hex.decodeHex(strKey.toCharArray());
	        byte[] arrB = new byte[16]; // 创建一个空的16位字节数组（默认值为0）

	        for (int i = 0; i < arrBTmp.length && i < arrB.length; i++) {
	            arrB[i] = arrBTmp[i];
	        }
	        SecretKeySpec skeySpec = new SecretKeySpec(arrB, KEY_ALGORITHM_AES);
	        return skeySpec;
	    }
	
	/**
	 * AES加密并base64编码
	 * <功能详细描述>
	 * @param data
	 * @param password
	 * @return
	 * @throws Exception 
	 * @see [类、类#方法、类#成员]
	 */
	public static String AESEncodeBase64String(String data, String password) throws Exception {
		if (StringUtils.isBlank(data) || StringUtils.isBlank(password)) {
			return null;
		}
		Cipher cipher = Cipher.getInstance(AES_ECB_PKCS5Padding);
		byte[] byteContent = data.getBytes(ENCODING);
		cipher.init(Cipher.ENCRYPT_MODE, getKey(password));
		
		byte[] result = cipher.doFinal(byteContent);

		return Base64.encodeBase64String(result);
	}
	
	/**
	 * AES加密并Hex编码
	 * <功能详细描述>
	 * @param data
	 * @param password
	 * @return
	 * @throws Exception
	 * @see [类、类#方法、类#成员]
	 */
	public static String AESEncodeHexString(String data, String password) throws Exception {
		if (StringUtils.isBlank(data) || StringUtils.isBlank(password)) {
			return null;
		}
		Cipher cipher = Cipher.getInstance(AES_ECB_PKCS5Padding);
		byte[] byteContent = data.getBytes(ENCODING);
		cipher.init(Cipher.ENCRYPT_MODE, getKey(password));
		
		byte[] result = cipher.doFinal(byteContent);

		return Hex.encodeHexString(result);
	}
	
	
	/**
	 * AES解密,data是base64编码格式
	 * <功能详细描述>
	 * @param data
	 * @param password
	 * @return
	 * @throws Exception
	 * @see [类、类#方法、类#成员]
	 */
	public static String AESDecodeBase64String(String data, String password) throws Exception {
		if (StringUtils.isBlank(data) || StringUtils.isBlank(password)) {
			return null;
		}
		byte[] content = Base64.decodeBase64(data);

		Cipher cipher = Cipher.getInstance(AES_ECB_PKCS5Padding);
		cipher.init(Cipher.DECRYPT_MODE, getKey(password));

		byte[] result = cipher.doFinal(content);
		return new String(result, ENCODING);
	}
	
	/**
	 * AES解密，data是十六进制格式
	 * <功能详细描述>
	 * @param data
	 * @param password
	 * @return
	 * @throws Exception
	 * @see [类、类#方法、类#成员]
	 */
	public static String AESDecodeHexString(String data, String password) throws Exception {
		if (StringUtils.isBlank(data) || StringUtils.isBlank(password)) {
			return null;
		}
		byte[] content = Hex.decodeHex(data.toCharArray());

		Cipher cipher = Cipher.getInstance(AES_ECB_PKCS5Padding);
		cipher.init(Cipher.DECRYPT_MODE, getKeyHex(password));

		byte[] result = cipher.doFinal(content);
		return new String(result, ENCODING);
	}
	
	/**
	 * AES_CBC_PKCS5Padding方式加密
	 * <功能详细描述>
	 * @param data
	 * @param password
	 * @return
	 * @throws Exception
	 * @see [类、类#方法、类#成员]
	 */
	public static String AESCBCP5EncodeBase64String(String data, String password) throws Exception {
		if (StringUtils.isBlank(data) || StringUtils.isBlank(password)) {
			return null;
		}
		byte[] content = data.getBytes(ENCODING);

		Cipher cipher = Cipher.getInstance(AES_CBC_PKCS5Padding);
		IvParameterSpec iv = new IvParameterSpec(IV.getBytes(ENCODING));
		cipher.init(Cipher.ENCRYPT_MODE, getKey(password), iv);

		byte[] result = cipher.doFinal(content);
		return Base64.encodeBase64String(result);
	}
	
	/**
	 * AES_CBC_PKCS5Padding方式解密
	 * <功能详细描述>
	 * @param data
	 * @param password
	 * @return
	 * @throws Exception
	 * @see [类、类#方法、类#成员]
	 */
	public static String AESCBCP5DecodeBase64String(String data, String password) throws Exception {
		if (StringUtils.isBlank(data) || StringUtils.isBlank(password)) {
			return null;
		}
		byte[] content = Base64.decodeBase64(data);

		Cipher cipher = Cipher.getInstance(AES_CBC_PKCS5Padding);
		IvParameterSpec iv = new IvParameterSpec(IV.getBytes(ENCODING));
		cipher.init(Cipher.DECRYPT_MODE, getKey(password), iv);

		byte[] result = cipher.doFinal(content);
		return new String(result, ENCODING);
	}
	
	
	/**
	* RSA签名并base64编码
	* @param content 待签名数据
	* @param privateKey 商户私钥
	* @param input_charset 编码格式
	* @return 签名值
	*/
	public static String sign(String content, String privateKey, String input_charset)
	{
        try 
        {
        	PKCS8EncodedKeySpec priPKCS8 	= new PKCS8EncodedKeySpec( Base64.decodeBase64(privateKey) );
        	KeyFactory keyf 				= KeyFactory.getInstance("RSA");
        	PrivateKey priKey 				= keyf.generatePrivate(priPKCS8);

            Signature signature = Signature
                .getInstance(SIGN_ALGORITHMS);

            signature.initSign(priKey);
            signature.update( content.getBytes(input_charset) );

            byte[] signed = signature.sign();

            return Base64.encodeBase64String(signed);
        }
        catch (Exception e)
        {
        	e.printStackTrace();
        }

        return null;
    }

	/**
	 * 签名并Hex编码
	 * <功能详细描述>
	 * @param content
	 * @param privateKey
	 * @param input_charset
	 * @return
	 * @see [类、类#方法、类#成员]
	 */
	public static String signHex(String content, String privateKey, String input_charset)
	{
        try
        {
        	PKCS8EncodedKeySpec priPKCS8 	= new PKCS8EncodedKeySpec( Base64.decodeBase64(privateKey) );
        	KeyFactory keyf 				= KeyFactory.getInstance("RSA");
        	PrivateKey priKey 				= keyf.generatePrivate(priPKCS8);

            Signature signature = Signature
                .getInstance(SIGN_ALGORITHMS);

            signature.initSign(priKey);
            signature.update( content.getBytes(input_charset) );

            byte[] signed = signature.sign();

            return Hex.encodeHexString(signed);
        }
        catch (Exception e)
        {
        	e.printStackTrace();
        }

        return null;
    }

	/**
	* RSA验签名检查（数据和）
	* @param content 待签名数据
	* @param sign 签名值
	* @param public_key  公钥
	* @param input_charset 编码格式
	* @return 布尔值
	*/
	public static boolean verify(String content, String sign, String public_key, String input_charset)
	{
		try
		{
			KeyFactory keyFactory = KeyFactory.getInstance("RSA");
	        byte[] encodedKey = Base64.decodeBase64(public_key);
	        PublicKey pubKey = keyFactory.generatePublic(new X509EncodedKeySpec(encodedKey));


			Signature signature = Signature
			.getInstance(SIGN_ALGORITHMS);

			signature.initVerify(pubKey);
			signature.update( content.getBytes(input_charset) );

			boolean bverify = signature.verify( Base64.decodeBase64(sign) );
			return bverify;

		}
		catch (Exception e)
		{
			e.printStackTrace();
		}

		return false;
	}

	/**
	 * 验证签名sign是Hex编码的数据
	 * <功能详细描述>
	 * @param content
	 * @param sign
	 * @param public_key
	 * @param input_charset
	 * @return
	 * @see [类、类#方法、类#成员]
	 */
	public static boolean verifyHex(String content, String sign, String public_key, String input_charset)
	{
		try
		{
			KeyFactory keyFactory = KeyFactory.getInstance("RSA");
	        byte[] encodedKey = Base64.decodeBase64(public_key);
	        PublicKey pubKey = keyFactory.generatePublic(new X509EncodedKeySpec(encodedKey));


			Signature signature = Signature
			.getInstance(SIGN_ALGORITHMS);
		
			signature.initVerify(pubKey);
			signature.update(content.getBytes(input_charset) );
		
			boolean bverify = signature.verify(Hex.decodeHex(sign.toCharArray()) );
			return bverify;
			
		} 
		catch (Exception e) 
		{
			e.printStackTrace();
		}
		
		return false;
	}
	
	/**
	 * RSA加密
	 * <功能详细描述>
	 * @param publicKey
	 * @param data
	 * @return
	 * @see [类、类#方法、类#成员]
	 */
	public static byte[] encryptRSA(PublicKey publicKey, byte[] data) {
		try {
			Cipher cipher = Cipher.getInstance("RSA");
			cipher.init(Cipher.ENCRYPT_MODE, publicKey);
			return cipher.doFinal(data);
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}
	
	/**
	 * RSA公钥加密并Base64编码
	 * <功能详细描述>
	 * @param publicKey
	 * @param data
	 * @return
	 * @see [类、类#方法、类#成员]
	 */
	public static String encryptRSA(String publicKey, byte[] data) {
		try {
			PublicKey pubKey = getPublicKey(publicKey);
			return Base64.encodeBase64String(encryptRSA(pubKey, data));
		} catch (Exception e) {
			return null;
		}
	}
	
	/**
	 * RSA公钥加密并Hex编码
	 * <功能详细描述>
	 * @param publicKey
	 * @param data
	 * @return
	 * @see [类、类#方法、类#成员]
	 */
	public static String encryptRSAHex(String publicKey, byte[] data) {
		try {
			PublicKey pubKey = getPublicKey(publicKey);
			return Hex.encodeHexString(encryptRSA(pubKey, data));
		} catch (Exception e) {
			return null;
		}
	}
	
	/**
	 * RSA解密
	 * <功能详细描述>
	 * @param privateKey
	 * @param data
	 * @return
	 * @see [类、类#方法、类#成员]
	 */
	public static byte[] decryptRSA(PrivateKey privateKey, byte[] data) {
		try {
			Cipher cipher = Cipher.getInstance("RSA");
			cipher.init(Cipher.DECRYPT_MODE, privateKey);
			return cipher.doFinal(data);
		} catch (Exception e) {
			return null;
		}
	}
	
	/**
	 * RSA解密
	 * <功能详细描述>
	 * @param privateKey
	 * @param data
	 * @return
	 * @see [类、类#方法、类#成员]
	 */
	public static String decryptRSA(String privateKey, byte[] data) {
		try {
			PrivateKey priKey = getPrivateKey(privateKey);
			return new String(decryptRSA(priKey, data), "utf-8");
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}
	
	/**
	 * RSA加密HEX编码
	 * <功能详细描述>
	 * @param privateKey
	 * @param data
	 * @return
	 * @see [类、类#方法、类#成员]
	 */
	public static String decryptRSAHex(String privateKey, byte[] data) {
		try {
			PrivateKey priKey = getPrivateKey(privateKey);
			return Hex.encodeHexString(decryptRSA(priKey, data));
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}
	
	
	/**
	 * 获得私钥
	 * <功能详细描述>
	 * @param key
	 * @return
	 * @throws Exception
	 * @see [类、类#方法、类#成员]
	 */
	public static PrivateKey getPrivateKey(String key) throws Exception {

		byte[] keyBytes;
		
		keyBytes = Base64.decodeBase64(key);
		
		PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);
		
		KeyFactory keyFactory = KeyFactory.getInstance("RSA");
		
		PrivateKey privateKey = keyFactory.generatePrivate(keySpec);
		
		return privateKey;
	}
	
	/**
	 * 获取公钥
	 * <功能详细描述>
	 * @param key
	 * @return
	 * @throws Exception
	 * @see [类、类#方法、类#成员]
	 */
	public static PublicKey getPublicKey(String key) throws Exception {
		byte[] keyBytes;
		
		keyBytes = Base64.decodeBase64(key);
		
		X509EncodedKeySpec bobPubKeySpec = new X509EncodedKeySpec(keyBytes);
		
		KeyFactory keyFactory = KeyFactory.getInstance("RSA");
		
		PublicKey publicKey = keyFactory.generatePublic(bobPubKeySpec);
		
		return publicKey;
	}
}
