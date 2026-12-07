import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Lop giao dien Console:
 * Nap da ngon ngu (VI/EN) tu thu muc language/, hien thi Menu,
 * in bang danh ba ASCII can chinh cot, thong ke va kiem soat ngoai le nhap lieu.
 */
public class ConsoleUI {
    private final Scanner scanner;
    private final Map<String, String> messages = new HashMap<>();
    private String currentLang = "VI";

    public ConsoleUI(Scanner scanner, String initialLang) {
        this.scanner = scanner;
        loadLanguage(initialLang);
    }

    /**
     * Nap bo tu dien ngon ngu tu thu muc language/ (UTF-8).
     */
    public void loadLanguage(String langCode) {
        this.currentLang = (langCode != null && langCode.equalsIgnoreCase("EN")) ? "EN" : "VI";
        messages.clear();
        String path = "language/" + currentLang.toLowerCase() + ".lang";
        File file = new File(path);
        if (!file.exists()) {
            file = new File("language/vi.lang");
        }
        if (file.exists()) {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    int idx = line.indexOf('=');
                    if (idx > 0) {
                        String key = line.substring(0, idx).trim();
                        String value = line.substring(idx + 1);
                        messages.put(key, value);
                    }
                }
            } catch (IOException e) {
                System.err.println("Loi nap tep ngon ngu: " + e.getMessage());
            }
        }
    }

    public String getCurrentLang() {
        return currentLang;
    }

    public String msg(String key) {
        return messages.getOrDefault(key, key);
    }

    public String msgf(String key, Object... args) {
        return String.format(msg(key), args);
    }

    // ==================== TIEN ICH NHAP / XUAT AN TOAN ====================

    public String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return "";
        }
        return scanner.nextLine().trim();
    }

    public int readInt(String prompt) {
        while (true) {
            String raw = readLine(prompt);
            try {
                return Integer.parseInt(raw);
            } catch (NumberFormatException e) {
                System.out.println("  [!] " + msg("app.invalid_number"));
            }
        }
    }

    public void pause() {
        System.out.print("\n  " + msg("app.press_enter"));
        if (scanner.hasNextLine()) {
            scanner.nextLine();
        }
    }

    public void printHeader(String title) {
        String border = "================================================================================";
        System.out.println("\n" + border);
        int padding = Math.max(2, (border.length() - title.length()) / 2);
        System.out.println(" ".repeat(padding) + title);
        System.out.println(border);
    }

    // ==================== MAN HINH KHOI DONG & XAC THUC ====================

    public String showStartupLanguagePrompt(String savedLang) {
        System.out.println("================================================================================");
        System.out.println("                " + msg("app.banner"));
        System.out.println("             " + msg("app.subtitle"));
        System.out.println("================================================================================");
        System.out.println("  LANGUAGE / NGON NGU (Saved / Da luu: " + savedLang + ")");
        System.out.println("  [Enter] Tiep tuc voi ngon ngu da luu / Continue with " + savedLang);
        System.out.println("  [1] Tieng Viet (VI)   |   [2] English (EN)");
        System.out.println("--------------------------------------------------------------------------------");
        String choice = readLine("  Chon / Select (Enter / 1 / 2): ");
        if (choice.equals("1")) {
            return "VI";
        } else if (choice.equals("2")) {
            return "EN";
        }
        return savedLang;
    }

    public int showAuthMenu() {
        printHeader(msg("auth.title") + " [" + currentLang + "]");
        System.out.println("  " + msg("auth.login"));
        System.out.println("  " + msg("auth.register"));
        System.out.println("  " + msg("auth.change_lang"));
        System.out.println("  " + msg("auth.exit"));
        System.out.println("--------------------------------------------------------------------------------");
        return readInt("  " + msg("auth.choose"));
    }

    public int showMainMenu(User user, int totalContacts, String sortMode) {
        printHeader(msg("menu.title"));
        System.out.println("  " + msgf("menu.user_info", user.getDisplayName(), user.getUsername(), totalContacts, sortMode));
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("  " + msg("menu.1"));
        System.out.println("  " + msg("menu.2"));
        System.out.println("  " + msg("menu.3"));
        System.out.println("  " + msg("menu.4"));
        System.out.println("  " + msg("menu.5"));
        System.out.println("  " + msg("menu.6"));
        System.out.println("  " + msg("menu.7"));
        System.out.println("  " + msg("menu.8"));
        System.out.println("  " + msg("menu.9"));
        System.out.println("  " + msg("menu.0"));
        System.out.println("--------------------------------------------------------------------------------");
        return readInt("  " + msg("menu.choose"));
    }

    // ==================== HIEN THI BANG DANH BA ASCII ====================

    public void printContactTable(List<Contact> list) {
        if (list == null || list.isEmpty()) {
            System.out.println("\n  [i] " + msg("table.empty"));
            return;
        }
        String line = "+------+------------------------+--------------+------------------------+-----------+-----+------------------+";
        String fmt  = "| %-4s | %-22s | %-12s | %-22s | %-9s | %-3s | %-16s |%n";

        System.out.println(line);
        System.out.printf(fmt,
                msg("table.id"),
                truncate(msg("table.name"), 22),
                truncate(msg("table.phone"), 12),
                truncate(msg("table.email"), 22),
                truncate(msg("table.group"), 9),
                truncate(msg("table.fav"), 3),
                truncate(msg("table.address"), 16));
        System.out.println(line);

        for (Contact c : list) {
            System.out.printf(fmt,
                    String.valueOf(c.getId()),
                    truncate(c.getFullName(), 22),
                    truncate(c.getPhoneNumber(), 12),
                    truncate(c.getEmail().isEmpty() ? "-" : c.getEmail(), 22),
                    truncate(c.getGroup(), 9),
                    c.isFavorite() ? " * " : "   ",
                    truncate(c.getAddress().isEmpty() ? "-" : c.getAddress(), 16));
        }
        System.out.println(line);
        System.out.println("  " + msgf("table.total", list.size()));
    }

    public void printContactDetail(Contact c) {
        System.out.println("--------------------------------------------------");
        System.out.println("  ID      : " + c.getId());
        System.out.println("  " + msg("table.name") + " : " + c.getFullName());
        System.out.println("  " + msg("table.phone") + " : " + c.getPhoneNumber());
        System.out.println("  " + msg("table.email") + " : " + (c.getEmail().isEmpty() ? "-" : c.getEmail()));
        System.out.println("  " + msg("table.address") + " : " + (c.getAddress().isEmpty() ? "-" : c.getAddress()));
        System.out.println("  " + msg("table.group") + " : " + c.getGroup());
        System.out.println("  " + msg("table.fav") + " : " + (c.isFavorite() ? "*" : "-"));
        System.out.println("  " + msg("table.note") + " : " + (c.getNote().isEmpty() ? "-" : c.getNote()));
        System.out.println("  " + msg("table.created") + " : " + c.getCreatedDate());
        System.out.println("--------------------------------------------------");
    }

    public void printGroupStatistics(Map<String, Integer> stats, int total, int favCount) {
        System.out.println("\n  " + msg("stats.group_section"));
        String line = "  +----------------------+----------+----------+";
        String fmt  = "  | %-20s | %8s | %8s |%n";
        System.out.println(line);
        System.out.printf(fmt,
                truncate(msg("stats.col_group"), 20),
                truncate(msg("stats.col_count"), 8),
                truncate(msg("stats.col_percent"), 8));
        System.out.println(line);

        for (Map.Entry<String, Integer> entry : stats.entrySet()) {
            double pct = (total == 0) ? 0.0 : (entry.getValue() * 100.0 / total);
            System.out.printf(fmt,
                    truncate(entry.getKey(), 20),
                    String.valueOf(entry.getValue()),
                    String.format("%.1f%%", pct));
        }
        System.out.println(line);
        System.out.println("  " + msgf("stats.total_contacts", total, favCount));
    }

    public String chooseGroupInput(String defaultGroup) {
        String raw = readLine("  " + msg("contact.choose_group"));
        if (raw.isEmpty()) {
            return defaultGroup;
        }
        switch (raw) {
            case "1": return "Gia dinh";
            case "2": return "Ban be";
            case "3": return "Cong viec";
            case "4": return "Khac";
            default:  return raw;
        }
    }

    private String truncate(String s, int maxLen) {
        if (s == null) {
            return "";
        }
        if (s.length() <= maxLen) {
            return s;
        }
        return s.substring(0, Math.max(0, maxLen - 2)) + "..";
    }
}
