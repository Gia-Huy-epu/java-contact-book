import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Quan ly thong tin tai khoan nguoi dung (username, displayName, mat khau bam SHA-256).
 * Luu tru danh sach tai khoan da ma hoa AES tai savedata/users.dat.
 */
public class User {
    public static final String USERS_FILE = "savedata/users.dat";
    private static final String USERNAME_REGEX = "^[A-Za-z0-9_]{3,20}$";

    private String username;
    private String displayName;
    private String passwordHash;

    public User(String username, String displayName, String passwordHash) {
        this.username = username;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getContactsFilePath() {
        return "savedata/contacts_" + username + ".dat";
    }

    public static boolean isValidUsername(String username) {
        return username != null && username.matches(USERNAME_REGEX);
    }

    /**
     * Tai toan bo danh sach tai khoan tu tep ma hoa AES.
     */
    public static List<User> loadAllUsers() {
        List<User> users = new ArrayList<>();
        File file = new File(USERS_FILE);
        if (!file.exists()) {
            return users;
        }
        try {
            String encrypted = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
            if (encrypted.isEmpty()) {
                return users;
            }
            String decrypted = Cypher.decryptAES(encrypted);
            String[] lines = decrypted.split("\\r?\\n");
            for (String line : lines) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 3) {
                    users.add(new User(parts[0], parts[1], parts[2]));
                }
            }
        } catch (Exception e) {
            System.err.println("Loi doc tep tai khoan: " + e.getMessage());
        }
        return users;
    }

    /**
     * Ma hoa AES va luu danh sach tai khoan xuong savedata/users.dat.
     */
    private static void saveAllUsers(List<User> users) throws Exception {
        File file = new File(USERS_FILE);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        StringBuilder sb = new StringBuilder();
        for (User u : users) {
            sb.append(sanitize(u.getUsername())).append("|")
              .append(sanitize(u.getDisplayName())).append("|")
              .append(u.getPasswordHash()).append("\n");
        }
        String encrypted = Cypher.encryptAES(sb.toString());
        Files.write(file.toPath(), encrypted.getBytes(StandardCharsets.UTF_8));
    }

    private static String sanitize(String s) {
        return s == null ? "" : s.replace("|", " ").replace("\n", " ").replace("\r", " ").trim();
    }

    public static boolean usernameExists(String username) {
        for (User u : loadAllUsers()) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Dang ky tai khoan moi, bam mat khau SHA-256, ma hoa AES va tao tep danh ba rieng.
     */
    public static User register(String username, String displayName, String rawPassword) throws Exception {
        List<User> users = loadAllUsers();
        String cleanUser = username.trim().toLowerCase();
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(cleanUser)) {
                return null;
            }
        }
        String hashed = Cypher.hashSHA256(rawPassword);
        User newUser = new User(cleanUser, displayName.trim(), hashed);
        users.add(newUser);
        saveAllUsers(users);

        // Khoi tao tep danh ba rong da ma hoa AES cho tai khoan moi
        File contactFile = new File(newUser.getContactsFilePath());
        if (!contactFile.exists()) {
            String emptyEncrypted = Cypher.encryptAES("");
            Files.write(contactFile.toPath(), emptyEncrypted.getBytes(StandardCharsets.UTF_8));
        }
        return newUser;
    }

    /**
     * Xac thuc dang nhap bang cach doi chieu chuoi bam SHA-256.
     */
    public static User login(String username, String rawPassword) throws Exception {
        if (username == null || rawPassword == null) {
            return null;
        }
        String cleanUser = username.trim().toLowerCase();
        String inputHash = Cypher.hashSHA256(rawPassword);
        for (User u : loadAllUsers()) {
            if (u.getUsername().equalsIgnoreCase(cleanUser) && u.getPasswordHash().equals(inputHash)) {
                return u;
            }
        }
        return null;
    }
}
