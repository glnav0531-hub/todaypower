package com.todaypower.widget;

import org.bouncycastle.asn1.gm.GMNamedCurves;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.crypto.digests.SM3Digest;
import org.bouncycastle.crypto.engines.SM2Engine;
import org.bouncycastle.crypto.engines.SM4Engine;
import org.bouncycastle.crypto.modes.CBCBlockCipher;
import org.bouncycastle.crypto.paddings.PKCS7Padding;
import org.bouncycastle.crypto.paddings.PaddedBufferedBlockCipher;
import org.bouncycastle.crypto.params.ECDomainParameters;
import org.bouncycastle.crypto.params.ECPublicKeyParameters;
import org.bouncycastle.crypto.params.KeyParameter;
import org.bouncycastle.crypto.params.ParametersWithIV;
import org.bouncycastle.crypto.params.ParametersWithRandom;
import org.bouncycastle.math.ec.ECPoint;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * 国网 95598 网关用到的国密实现：SM4-CBC/PKCS7、SM3、SM2(C1C3C2)。
 * 口径与参考实现 utils/crypt.py 对齐：
 *   - SM4 密钥取 key 字节的前 16 位，IV = 前 8 字节 + 后 8 字节；
 *   - SM2 加密的明文是“字符串按 UTF-8 取十六进制后的 ASCII 字节”，输出 04||C1||C3||C2。
 * 不依赖 android.* 类，可在普通 JVM 上做单元自测。
 */
public final class SmCrypto {
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private static final String KEY_CHARS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final SecureRandom RNG = new SecureRandom();

    private SmCrypto() {}

    public static String toHex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(out);
    }

    /** e(32, 16, 2)：16 位随机字母数字（数字 + 小写 + 大写）。 */
    public static String randomKey(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(KEY_CHARS.charAt(RNG.nextInt(KEY_CHARS.length())));
        }
        return sb.toString();
    }

    private static byte[] sm4Key(String key) {
        byte[] kb = key.getBytes(StandardCharsets.UTF_8);
        return Arrays.copyOf(kb, 16);
    }

    private static byte[] sm4Iv(String key) {
        byte[] kb = key.getBytes(StandardCharsets.UTF_8);
        byte[] iv = new byte[16];
        System.arraycopy(kb, 0, iv, 0, 8);
        System.arraycopy(kb, kb.length - 8, iv, 8, 8);
        return iv;
    }

    private static byte[] sm4(boolean encrypt, byte[] input, String key) {
        try {
            PaddedBufferedBlockCipher cipher = new PaddedBufferedBlockCipher(
                    new CBCBlockCipher(new SM4Engine()), new PKCS7Padding());
            cipher.init(encrypt, new ParametersWithIV(new KeyParameter(sm4Key(key)), sm4Iv(key)));
            byte[] out = new byte[cipher.getOutputSize(input.length)];
            int len = cipher.processBytes(input, 0, input.length, out, 0);
            len += cipher.doFinal(out, len);
            return Arrays.copyOf(out, len);
        } catch (Exception e) {
            throw new RuntimeException("SM4 error: " + e.getMessage(), e);
        }
    }

    public static String sm4Encrypt(String plain, String key) {
        byte[] enc = sm4(true, plain.getBytes(StandardCharsets.UTF_8), key);
        return Base64.getEncoder().encodeToString(enc);
    }

    public static String sm4Decrypt(String base64, String key) {
        byte[] dec = sm4(false, Base64.getDecoder().decode(base64), key);
        return new String(dec, StandardCharsets.UTF_8);
    }

    public static String sm3Hex(String text) {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        SM3Digest digest = new SM3Digest();
        digest.update(data, 0, data.length);
        byte[] out = new byte[digest.getDigestSize()];
        digest.doFinal(out, 0);
        return toHex(out);
    }

    /** d(data, publicKey)：对字符串的十六进制表示做 SM2 加密，返回 04||C1||C3||C2 的十六进制。 */
    public static String sm2Encrypt(String data, String publicKeyHex) {
        try {
            String hex = toHex(data.getBytes(StandardCharsets.UTF_8));
            String pk = publicKeyHex.startsWith("04") && publicKeyHex.length() == 130
                    ? publicKeyHex.substring(2) : publicKeyHex;
            X9ECParameters x9 = GMNamedCurves.getByName("sm2p256v1");
            ECDomainParameters domain = new ECDomainParameters(x9.getCurve(), x9.getG(), x9.getN(), x9.getH());
            BigInteger x = new BigInteger(pk.substring(0, 64), 16);
            BigInteger y = new BigInteger(pk.substring(64, 128), 16);
            ECPoint point = x9.getCurve().createPoint(x, y);
            SM2Engine engine = new SM2Engine(SM2Engine.Mode.C1C3C2);
            engine.init(true, new ParametersWithRandom(new ECPublicKeyParameters(point, domain), RNG));
            byte[] in = hex.getBytes(StandardCharsets.UTF_8);
            byte[] out = engine.processBlock(in, 0, in.length);
            return toHex(out);
        } catch (Exception e) {
            throw new RuntimeException("SM2 error: " + e.getMessage(), e);
        }
    }
}