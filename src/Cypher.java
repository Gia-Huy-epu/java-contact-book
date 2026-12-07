import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

/**
 * Module bao mat cuc bo: bam mat khau mot chieu SHA-256
 * va ma hoa / giai ma doi xung AES cho tep du lieu trong savedata/.
 */
public class Cypher {
    // Khoa AES 128-bit (dung 16 byte)
    private static final String DEFAULT_SECRET_KEY = "EPU_Nhom22_AES16";
    private static final String AES_TRANSFORMATION = "AES/ECB/PKCS5Padding";

    /**
     * Bam chuoi dau vao bang thuat toan SHA-256 tra ve 64 ky tu hex.
     */
    public static String hashSHA256(String input) throws Exception {
        if (input == null) {
            input = "";
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] encodedHash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : encodedHash) {
            hexString.append(String.format("%02x", b));
        }
        return hexString.toString();
    }

    /**
     * Ma hoa chuoi van ban bang AES va ma hoa Base64 de luu tep an toan.
     */
    public static String encryptAES(String data, String secretKey) throws Exception {
        if (data == null) {
            data = "";
        }
        SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "AES");
        Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, keySpec);
        byte[] encrypted = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    /**
     * Giai ma chuoi Base64 da ma hoa AES ve van ban goc UTF-8.
     */
    public static String decryptAES(String cipherText, String secretKey) throws Exception {
        if (cipherText == null || cipherText.trim().isEmpty()) {
            return "";
        }
        SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "AES");
        Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, keySpec);
        byte[] decoded = Base64.getDecoder().decode(cipherText.trim());
        return new String(cipher.doFinal(decoded), StandardCharsets.UTF_8);
    }

    public static String encryptAES(String data) throws Exception {
        return encryptAES(data, DEFAULT_SECRET_KEY);
    }

    public static String decryptAES(String cipherText) throws Exception {
        return decryptAES(cipherText, DEFAULT_SECRET_KEY);
    }
}
