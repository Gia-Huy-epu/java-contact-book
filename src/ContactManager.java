import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Loi nghiep vu so danh ba:
 * CRUD, kiem tra Regex SDT/Email, chong trung SDT, tim kiem tieng Viet khong dau,
 * loc nhom/yeu thich, sap xep Comparator, thong ke, nhap/xuat CSV va luu ma hoa AES.
 */
public class ContactManager {
    private static final String PHONE_REGEX = "^(0|\\+84)[0-9]{9}$";
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private final User currentUser;
    private final List<Contact> contacts = new ArrayList<>();
    private int nextId = 1;

    public static class ImportResult {
        public final int imported;
        public final int skippedDuplicates;
        public final int invalidRows;

        public ImportResult(int imported, int skippedDuplicates, int invalidRows) {
            this.imported = imported;
            this.skippedDuplicates = skippedDuplicates;
            this.invalidRows = invalidRows;
        }
    }

    public ContactManager(User currentUser) {
        this.currentUser = currentUser;
        loadFromFile();
    }

    // ==================== KIEM TRA DINH DANG & CHONG TRUNG ====================

    public boolean isValidPhone(String phone) {
        return phone != null && phone.trim().matches(PHONE_REGEX);
    }

    public boolean isValidEmail(String email) {
        return email == null || email.trim().isEmpty() || email.trim().matches(EMAIL_REGEX);
    }

    private String normalizePhoneForCompare(String phone) {
        if (phone == null) {
            return "";
        }
        String p = phone.trim();
        if (p.startsWith("+84")) {
            return "0" + p.substring(3);
        }
        return p;
    }

    public boolean isPhoneDuplicate(String phone, int excludeId) {
        String target = normalizePhoneForCompare(phone);
        for (Contact c : contacts) {
            if (c.getId() != excludeId && normalizePhoneForCompare(c.getPhoneNumber()).equals(target)) {
                return true;
            }
        }
        return false;
    }

    // ==================== CHUAN HOA CHUOI TIENG VIET ====================

    public static String normalizeText(String input) {
        if (input == null) {
            return "";
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        return DIACRITICS_PATTERN.matcher(normalized).replaceAll("")
                .replace('\u0111', 'd')
                .replace('\u0110', 'D')
                .toLowerCase()
                .trim();
    }

    // ==================== NGHIEP VU CRUD ====================

    public Contact addContact(String fullName, String phone, String email,
                              String address, String group, boolean favorite, String note) {
        Contact contact = new Contact(nextId++, fullName, phone, email, address, group, favorite, note);
        contacts.add(contact);
        saveToFile();
        return contact;
    }

    public List<Contact> getAllContacts() {
        return new ArrayList<>(contacts);
    }

    public int getTotalCount() {
        return contacts.size();
    }

    public Contact findById(int id) {
        for (Contact c : contacts) {
            if (c.getId() == id) {
                return c;
            }
        }
        return null;
    }

    public boolean updateContact(int id, String fullName, String phone, String email,
                                 String address, String group, Boolean favorite, String note) {
        Contact c = findById(id);
        if (c == null) {
            return false;
        }
        if (fullName != null && !fullName.trim().isEmpty()) {
            c.setFullName(fullName);
        }
        if (phone != null && !phone.trim().isEmpty()) {
            c.setPhoneNumber(phone);
        }
        if (email != null) {
            c.setEmail(email);
        }
        if (address != null) {
            c.setAddress(address);
        }
        if (group != null && !group.trim().isEmpty()) {
            c.setGroup(group);
        }
        if (favorite != null) {
            c.setFavorite(favorite);
        }
        if (note != null) {
            c.setNote(note);
        }
        saveToFile();
        return true;
    }

    public boolean deleteContact(int id) {
        Contact target = findById(id);
        if (target == null) {
            return false;
        }
        contacts.remove(target);
        saveToFile();
        return true;
    }

    // ==================== TIM KIEM, LOC, SAP XEP & THONG KE ====================

    public List<Contact> search(String keyword) {
        String key = normalizeText(keyword);
        List<Contact> results = new ArrayList<>();
        if (key.isEmpty()) {
            return getAllContacts();
        }
        for (Contact c : contacts) {
            if (normalizeText(c.getFullName()).contains(key)
                    || c.getPhoneNumber().contains(key)
                    || normalizePhoneForCompare(c.getPhoneNumber()).contains(key)
                    || normalizeText(c.getEmail()).contains(key)
                    || normalizeText(c.getGroup()).contains(key)
                    || normalizeText(c.getAddress()).contains(key)
                    || normalizeText(c.getNote()).contains(key)) {
                results.add(c);
            }
        }
        return results;
    }

    public List<Contact> filterByGroup(String group) {
        String key = normalizeText(group);
        List<Contact> results = new ArrayList<>();
        for (Contact c : contacts) {
            if (normalizeText(c.getGroup()).equals(key)) {
                results.add(c);
            }
        }
        return results;
    }

    public List<Contact> filterFavorites() {
        List<Contact> results = new ArrayList<>();
        for (Contact c : contacts) {
            if (c.isFavorite()) {
                results.add(c);
            }
        }
        return results;
    }

    public void sortContacts(String sortMode) {
        Collator viCollator = Collator.getInstance(Locale.forLanguageTag("vi-VN"));
        viCollator.setStrength(Collator.PRIMARY);

        Comparator<Contact> comparator;
        if ("NAME_DESC".equalsIgnoreCase(sortMode)) {
            comparator = (a, b) -> viCollator.compare(b.getFullName(), a.getFullName());
        } else if ("CREATED_DESC".equalsIgnoreCase(sortMode)) {
            comparator = Comparator.comparing(Contact::getCreatedDate).reversed()
                    .thenComparing(Comparator.comparingInt(Contact::getId).reversed());
        } else {
            comparator = (a, b) -> viCollator.compare(a.getFullName(), b.getFullName());
        }
        contacts.sort(comparator);
    }

    public Map<String, Integer> getGroupStatistics() {
        Map<String, Integer> stats = new LinkedHashMap<>();
        stats.put("Gia dinh", 0);
        stats.put("Ban be", 0);
        stats.put("Cong viec", 0);
        stats.put("Khac", 0);

        for (Contact c : contacts) {
            String g = c.getGroup();
            String matchedKey = g;
            for (String preset : stats.keySet()) {
                if (normalizeText(preset).equals(normalizeText(g))) {
                    matchedKey = preset;
                    break;
                }
            }
            stats.put(matchedKey, stats.getOrDefault(matchedKey, 0) + 1);
        }
        return stats;
    }

    // ==================== LUU TRU MA HOA AES (SAVEDATA/) ====================

    public void loadFromFile() {
        contacts.clear();
        nextId = 1;
        File file = new File(currentUser.getContactsFilePath());
        if (!file.exists()) {
            return;
        }
        try {
            String encrypted = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
            if (encrypted.isEmpty()) {
                return;
            }
            String decrypted = Cypher.decryptAES(encrypted);
            if (decrypted.trim().isEmpty()) {
                return;
            }
            String[] lines = decrypted.split("\\r?\\n");
            int maxId = 0;
            for (String line : lines) {
                if (line.trim().isEmpty() || line.startsWith("ID,FullName")) {
                    continue;
                }
                Contact c = Contact.fromCsvRow(line);
                if (c != null) {
                    contacts.add(c);
                    if (c.getId() > maxId) {
                        maxId = c.getId();
                    }
                }
            }
            nextId = maxId + 1;
        } catch (Exception e) {
            System.err.println("Loi giai ma du lieu danh ba: " + e.getMessage());
        }
    }

    public void saveToFile() {
        File file = new File(currentUser.getContactsFilePath());
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try {
            StringBuilder sb = new StringBuilder();
            for (Contact c : contacts) {
                sb.append(c.toCsvRow()).append("\n");
            }
            String encrypted = Cypher.encryptAES(sb.toString());
            Files.write(file.toPath(), encrypted.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            System.err.println("Loi luu tep danh ba ma hoa: " + e.getMessage());
        }
    }

    // ==================== NHAP / XUAT TEP CSV (EXPORTS/) ====================

    public String getDefaultExportPath() {
        return "exports/contacts_" + currentUser.getUsername() + ".csv";
    }

    /**
     * Xuat danh ba ra tep .CSV chuan UTF-8 BOM de mo truc tiep tren Excel khong loi font.
     */
    public String exportToCsv() throws Exception {
        String path = getDefaultExportPath();
        File file = new File(path);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (FileOutputStream fos = new FileOutputStream(file);
             OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
             BufferedWriter writer = new BufferedWriter(osw)) {
            writer.write('\uFEFF');
            writer.write(Contact.CSV_HEADER);
            writer.newLine();
            for (Contact c : contacts) {
                writer.write(c.toCsvRow());
                writer.newLine();
            }
        }
        return path;
    }

    /**
     * Nhap danh ba tu tep .CSV, kiem tra Regex va tu dong bo qua ban ghi trung SDT.
     */
    public ImportResult importFromCsv(String filePath) throws Exception {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new IllegalArgumentException("FILE_NOT_FOUND");
        }
        int imported = 0;
        int skippedDuplicates = 0;
        int invalidRows = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            boolean isFirstLine = true;
            while ((line = reader.readLine()) != null) {
                if (isFirstLine) {
                    isFirstLine = false;
                    if (line.startsWith("\uFEFF")) {
                        line = line.substring(1);
                    }
                    if (line.toLowerCase().startsWith("id,fullname")) {
                        continue;
                    }
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                Contact parsed = Contact.fromCsvRow(line);
                if (parsed == null
                        || parsed.getFullName().isEmpty()
                        || !isValidPhone(parsed.getPhoneNumber())
                        || !isValidEmail(parsed.getEmail())) {
                    invalidRows++;
                    continue;
                }
                if (isPhoneDuplicate(parsed.getPhoneNumber(), -1)) {
                    skippedDuplicates++;
                    continue;
                }
                parsed.setId(nextId++);
                contacts.add(parsed);
                imported++;
            }
        }
        if (imported > 0) {
            saveToFile();
        }
        return new ImportResult(imported, skippedDuplicates, invalidRows);
    }
}
