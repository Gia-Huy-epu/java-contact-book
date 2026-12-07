import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Lop thuc the (Model) dai dien cho mot lien he trong so danh ba.
 */
public class Contact {
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final String CSV_HEADER = "ID,FullName,PhoneNumber,Email,Address,Group,Favorite,Note,CreatedDate";

    private int id;
    private String fullName;
    private String phoneNumber;
    private String email;
    private String address;
    private String group;
    private boolean favorite;
    private String note;
    private String createdDate;

    public Contact(int id, String fullName, String phoneNumber, String email,
                   String address, String group, boolean favorite, String note, String createdDate) {
        this.id = id;
        this.fullName = safe(fullName);
        this.phoneNumber = safe(phoneNumber);
        this.email = safe(email);
        this.address = safe(address);
        this.group = safe(group).isEmpty() ? "Khac" : safe(group);
        this.favorite = favorite;
        this.note = safe(note);
        this.createdDate = (createdDate == null || createdDate.trim().isEmpty())
                ? LocalDateTime.now().format(DATE_FORMATTER)
                : createdDate.trim();
    }

    public Contact(int id, String fullName, String phoneNumber, String email,
                   String address, String group, boolean favorite, String note) {
        this(id, fullName, phoneNumber, email, address, group, favorite, note,
                LocalDateTime.now().format(DATE_FORMATTER));
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = safe(fullName); }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = safe(phoneNumber); }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = safe(email); }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = safe(address); }

    public String getGroup() { return group; }
    public void setGroup(String group) { this.group = safe(group).isEmpty() ? "Khac" : safe(group); }

    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = safe(note); }

    public String getCreatedDate() { return createdDate; }
    public void setCreatedDate(String createdDate) { this.createdDate = safe(createdDate); }

    /**
     * Chuyen doi Contact thanh 1 dong chuan CSV (xu ly dau phay va ngoac kep).
     */
    public String toCsvRow() {
        return String.join(",",
                String.valueOf(id),
                escapeCsv(fullName),
                escapeCsv(phoneNumber),
                escapeCsv(email),
                escapeCsv(address),
                escapeCsv(group),
                String.valueOf(favorite),
                escapeCsv(note),
                escapeCsv(createdDate)
        );
    }

    private static String escapeCsv(String field) {
        if (field == null) {
            return "";
        }
        String cleaned = field.replace("\r", " ").replace("\n", " ");
        if (cleaned.contains(",") || cleaned.contains("\"")) {
            return "\"" + cleaned.replace("\"", "\"\"") + "\"";
        }
        return cleaned;
    }

    /**
     * Phan tich 1 dong CSV thanh doi tuong Contact.
     */
    public static Contact fromCsvRow(String line) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }
        List<String> fields = parseCsvLine(line);
        if (fields.size() < 3) {
            return null;
        }
        try {
            int parsedId = Integer.parseInt(fields.get(0).trim());
            String name = fields.size() > 1 ? fields.get(1) : "";
            String phone = fields.size() > 2 ? fields.get(2) : "";
            String email = fields.size() > 3 ? fields.get(3) : "";
            String addr = fields.size() > 4 ? fields.get(4) : "";
            String grp = fields.size() > 5 ? fields.get(5) : "Khac";
            boolean fav = fields.size() > 6 && Boolean.parseBoolean(fields.get(6).trim());
            String nt = fields.size() > 7 ? fields.get(7) : "";
            String created = fields.size() > 8 ? fields.get(8) : "";
            return new Contact(parsedId, name, phone, email, addr, grp, fav, nt, created);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    result.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        result.add(current.toString());
        return result;
    }
}
