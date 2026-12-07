import java.io.File;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Diem khoi chay chuong trinh (ham main).
 * Dieu phoi luong chon ngon ngu, Dang nhap/Dang ky va vong lap Menu chinh (0-9).
 */
public class Main {
    private static ConfigManager configManager;
    private static ConsoleUI ui;
    private static ContactManager contactManager;
    private static User currentUser;

    public static void main(String[] args) {
        try {
            System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }

        ensureDirectories();
        Scanner scanner = (System.console() != null)
                ? new Scanner(System.console().reader())
                : new Scanner(System.in, StandardCharsets.UTF_8);
        configManager = new ConfigManager();
        ui = new ConsoleUI(scanner, configManager.getLanguage());

        // Chon ngon ngu khoi dong (Enter de dung ngon ngu da luu trong config/settings.cfg)
        String chosenLang = ui.showStartupLanguagePrompt(configManager.getLanguage());
        if (!chosenLang.equalsIgnoreCase(configManager.getLanguage())) {
            configManager.setLanguage(chosenLang);
        }
        ui.loadLanguage(configManager.getLanguage());

        boolean appRunning = true;
        while (appRunning) {
            currentUser = handleAuthentication();
            if (currentUser == null) {
                appRunning = false;
                break;
            }
            contactManager = new ContactManager(currentUser);
            contactManager.sortContacts(configManager.getDefaultSort());

            boolean stayLoggedIn = runMainMenuLoop();
            if (!stayLoggedIn) {
                appRunning = false;
            }
        }

        System.out.println("\n" + ui.msg("app.goodbye"));
        scanner.close();
    }

    private static void ensureDirectories() {
        String[] dirs = {"config", "language", "savedata", "exports"};
        for (String d : dirs) {
            File f = new File(d);
            if (!f.exists()) {
                f.mkdirs();
            }
        }
    }

    // ==================== LUONG XAC THUC (LOGIN / REGISTER) ====================

    private static User handleAuthentication() {
        while (true) {
            int choice = ui.showAuthMenu();
            switch (choice) {
                case 1: {
                    User loggedIn = doLogin();
                    if (loggedIn != null) {
                        return loggedIn;
                    }
                    break;
                }
                case 2:
                    doRegister();
                    break;
                case 3: {
                    String newLang = configManager.getLanguage().equals("VI") ? "EN" : "VI";
                    configManager.setLanguage(newLang);
                    ui.loadLanguage(newLang);
                    System.out.println("  [OK] " + ui.msg("settings.saved"));
                    break;
                }
                case 0:
                    return null;
                default:
                    System.out.println("  [!] " + ui.msg("app.invalid_choice"));
            }
        }
    }

    private static User doLogin() {
        String username = ui.readLine("  " + ui.msg("auth.username"));
        String password = ui.readLine("  " + ui.msg("auth.password"));
        if (username.isEmpty() || password.isEmpty()) {
            System.out.println("  [!] " + ui.msg("auth.err_empty"));
            return null;
        }
        try {
            User user = User.login(username, password);
            if (user == null) {
                System.out.println("  [!] " + ui.msg("auth.err_login_failed"));
                return null;
            }
            System.out.println("  [OK] " + ui.msgf("auth.login_success", user.getDisplayName()));
            return user;
        } catch (Exception e) {
            System.out.println("  [!] Error: " + e.getMessage());
            return null;
        }
    }

    private static void doRegister() {
        String username = ui.readLine("  " + ui.msg("auth.username"));
        if (!User.isValidUsername(username)) {
            System.out.println("  [!] " + ui.msg("auth.err_username_format"));
            return;
        }
        if (User.usernameExists(username)) {
            System.out.println("  [!] " + ui.msg("auth.err_username_exists"));
            return;
        }

        String displayName = ui.readLine("  " + ui.msg("auth.display_name"));
        if (displayName.isEmpty()) {
            System.out.println("  [!] " + ui.msg("auth.err_empty"));
            return;
        }

        String password = ui.readLine("  " + ui.msg("auth.password"));
        if (password.length() < 4) {
            System.out.println("  [!] " + ui.msg("auth.err_password_short"));
            return;
        }

        String confirm = ui.readLine("  " + ui.msg("auth.confirm_password"));
        if (!password.equals(confirm)) {
            System.out.println("  [!] " + ui.msg("auth.err_password_mismatch"));
            return;
        }

        try {
            User created = User.register(username, displayName, password);
            if (created != null) {
                System.out.println("  [OK] " + ui.msg("auth.register_success"));
            } else {
                System.out.println("  [!] " + ui.msg("auth.err_username_exists"));
            }
        } catch (Exception e) {
            System.out.println("  [!] Error: " + e.getMessage());
        }
    }

    // ==================== VONG LAP MENU CHINH (0 - 9) ====================

    private static boolean runMainMenuLoop() {
        while (true) {
            int choice = ui.showMainMenu(
                    currentUser,
                    contactManager.getTotalCount(),
                    configManager.getDefaultSort()
            );

            switch (choice) {
                case 1:
                    handleViewAllContacts();
                    break;
                case 2:
                    handleAddContact();
                    break;
                case 3:
                    handleSearchAndFilter();
                    break;
                case 4:
                    handleEditContact();
                    break;
                case 5:
                    handleDeleteContact();
                    break;
                case 6:
                    handleFavoritesAndStats();
                    break;
                case 7:
                    handleCsvImportExport();
                    break;
                case 8:
                    handleSettings();
                    break;
                case 9:
                    contactManager.saveToFile();
                    System.out.println("  [OK] " + ui.msg("auth.logout_success"));
                    return true;
                case 0:
                    contactManager.saveToFile();
                    return false;
                default:
                    System.out.println("  [!] " + ui.msg("app.invalid_choice"));
            }
        }
    }

    // 1. Xem toan bo danh ba (co phan trang theo page_size trong settings.cfg)
    private static void handleViewAllContacts() {
        ui.printHeader(ui.msg("list.title"));
        contactManager.sortContacts(configManager.getDefaultSort());
        List<Contact> all = contactManager.getAllContacts();
        if (all.isEmpty()) {
            ui.printContactTable(all);
            ui.pause();
            return;
        }
        int pageSize = configManager.getPageSize();
        if (all.size() <= pageSize) {
            ui.printContactTable(all);
            ui.pause();
            return;
        }
        int totalPages = (int) Math.ceil((double) all.size() / pageSize);
        int currentPage = 1;
        while (true) {
            int from = (currentPage - 1) * pageSize;
            int to = Math.min(from + pageSize, all.size());
            ui.printContactTable(all.subList(from, to));
            String cmd = ui.readLine("  " + ui.msgf("list.page_info", currentPage, totalPages, all.size()));
            if (cmd.equalsIgnoreCase("N") && currentPage < totalPages) {
                currentPage++;
            } else if (cmd.equalsIgnoreCase("P") && currentPage > 1) {
                currentPage--;
            } else if (cmd.equalsIgnoreCase("A")) {
                ui.printContactTable(all);
                ui.pause();
                break;
            } else if (cmd.equals("0") || cmd.isEmpty()) {
                break;
            }
        }
    }

    // 2. Them lien he moi (kiem tra Regex & chong trung SDT)
    private static void handleAddContact() {
        ui.printHeader(ui.msg("contact.add_title"));
        String name;
        while (true) {
            name = ui.readLine("  " + ui.msg("contact.enter_name"));
            if (!name.isEmpty()) {
                break;
            }
            System.out.println("  [!] " + ui.msg("contact.err_name_empty"));
        }

        String phone;
        while (true) {
            phone = ui.readLine("  " + ui.msg("contact.enter_phone"));
            if (!contactManager.isValidPhone(phone)) {
                System.out.println("  [!] " + ui.msg("contact.err_phone_invalid"));
                continue;
            }
            if (contactManager.isPhoneDuplicate(phone, -1)) {
                System.out.println("  [!] " + ui.msg("contact.err_phone_duplicate"));
                continue;
            }
            break;
        }

        String email;
        while (true) {
            email = ui.readLine("  " + ui.msg("contact.enter_email"));
            if (contactManager.isValidEmail(email)) {
                break;
            }
            System.out.println("  [!] " + ui.msg("contact.err_email_invalid"));
        }

        String address = ui.readLine("  " + ui.msg("contact.enter_address"));
        String group = ui.chooseGroupInput("Khac");
        String favRaw = ui.readLine("  " + ui.msg("contact.enter_fav"));
        boolean favorite = favRaw.equalsIgnoreCase("Y") || favRaw.equalsIgnoreCase("YES");
        String note = ui.readLine("  " + ui.msg("contact.enter_note"));

        Contact created = contactManager.addContact(name, phone, email, address, group, favorite, note);
        contactManager.sortContacts(configManager.getDefaultSort());
        System.out.println("  [OK] " + ui.msgf("contact.add_success", created.getId()));
        ui.pause();
    }

    // 3. Tim kiem khong dau, Loc nhom/Yeu thich & Sap xep
    private static void handleSearchAndFilter() {
        while (true) {
            ui.printHeader(ui.msg("search.title"));
            System.out.println("  " + ui.msg("search.opt1"));
            System.out.println("  " + ui.msg("search.opt2"));
            System.out.println("  " + ui.msg("search.opt3"));
            System.out.println("  " + ui.msg("search.opt4"));
            System.out.println("  " + ui.msg("search.opt0"));
            System.out.println("--------------------------------------------------------------------------------");
            int sub = ui.readInt("  " + ui.msg("auth.choose"));

            switch (sub) {
                case 1: {
                    String keyword = ui.readLine("  " + ui.msg("search.enter_keyword"));
                    ui.printContactTable(contactManager.search(keyword));
                    ui.pause();
                    break;
                }
                case 2: {
                    String grp = ui.chooseGroupInput("Gia dinh");
                    ui.printContactTable(contactManager.filterByGroup(grp));
                    ui.pause();
                    break;
                }
                case 3:
                    ui.printContactTable(contactManager.filterFavorites());
                    ui.pause();
                    break;
                case 4: {
                    String s = ui.readLine("  " + ui.msg("search.sort_prompt"));
                    String mode = "NAME_ASC";
                    if (s.equals("2")) {
                        mode = "NAME_DESC";
                    } else if (s.equals("3")) {
                        mode = "CREATED_DESC";
                    }
                    contactManager.sortContacts(mode);
                    System.out.println("  [OK] " + ui.msgf("search.sorted_msg", mode));
                    ui.printContactTable(contactManager.getAllContacts());
                    ui.pause();
                    break;
                }
                case 0:
                    return;
                default:
                    System.out.println("  [!] " + ui.msg("app.invalid_choice"));
            }
        }
    }

    // 4. Chinh sua lien he (Enter de giu nguyen truong cu)
    private static void handleEditContact() {
        ui.printHeader(ui.msg("contact.edit_title"));
        ui.printContactTable(contactManager.getAllContacts());
        if (contactManager.getTotalCount() == 0) {
            ui.pause();
            return;
        }
        int id = ui.readInt("  " + ui.msg("contact.enter_id"));
        Contact c = contactManager.findById(id);
        if (c == null) {
            System.out.println("  [!] " + ui.msgf("contact.not_found", id));
            ui.pause();
            return;
        }

        ui.printContactDetail(c);
        System.out.println("  " + ui.msg("contact.keep_hint"));

        String newName = ui.readLine("  " + ui.msg("contact.enter_name"));
        if (newName.isEmpty()) {
            newName = c.getFullName();
        }

        String newPhone;
        while (true) {
            newPhone = ui.readLine("  " + ui.msg("contact.enter_phone"));
            if (newPhone.isEmpty()) {
                newPhone = c.getPhoneNumber();
                break;
            }
            if (!contactManager.isValidPhone(newPhone)) {
                System.out.println("  [!] " + ui.msg("contact.err_phone_invalid"));
                continue;
            }
            if (contactManager.isPhoneDuplicate(newPhone, id)) {
                System.out.println("  [!] " + ui.msg("contact.err_phone_duplicate"));
                continue;
            }
            break;
        }

        String newEmail;
        while (true) {
            newEmail = ui.readLine("  " + ui.msg("contact.enter_email"));
            if (newEmail.isEmpty()) {
                newEmail = c.getEmail();
                break;
            }
            if (contactManager.isValidEmail(newEmail)) {
                break;
            }
            System.out.println("  [!] " + ui.msg("contact.err_email_invalid"));
        }

        String newAddr = ui.readLine("  " + ui.msg("contact.enter_address"));
        if (newAddr.isEmpty()) {
            newAddr = c.getAddress();
        }

        String newGroup = ui.chooseGroupInput(c.getGroup());

        String favRaw = ui.readLine("  " + ui.msg("contact.enter_fav"));
        Boolean newFav = c.isFavorite();
        if (favRaw.equalsIgnoreCase("Y") || favRaw.equalsIgnoreCase("YES")) {
            newFav = true;
        } else if (favRaw.equalsIgnoreCase("N") || favRaw.equalsIgnoreCase("NO")) {
            newFav = false;
        }

        String newNote = ui.readLine("  " + ui.msg("contact.enter_note"));
        if (newNote.isEmpty()) {
            newNote = c.getNote();
        }

        contactManager.updateContact(id, newName, newPhone, newEmail, newAddr, newGroup, newFav, newNote);
        System.out.println("  [OK] " + ui.msgf("contact.edit_success", id));
        ui.pause();
    }

    // 5. Xoa lien he co xac nhan Y/N
    private static void handleDeleteContact() {
        ui.printHeader(ui.msg("contact.delete_title"));
        ui.printContactTable(contactManager.getAllContacts());
        if (contactManager.getTotalCount() == 0) {
            ui.pause();
            return;
        }
        int id = ui.readInt("  " + ui.msg("contact.enter_id"));
        Contact c = contactManager.findById(id);
        if (c == null) {
            System.out.println("  [!] " + ui.msgf("contact.not_found", id));
            ui.pause();
            return;
        }

        ui.printContactDetail(c);
        String confirm = ui.readLine("  " + ui.msgf("contact.delete_confirm", c.getFullName(), c.getPhoneNumber()));
        if (confirm.equalsIgnoreCase("Y") || confirm.equalsIgnoreCase("YES")) {
            contactManager.deleteContact(id);
            System.out.println("  [OK] " + ui.msgf("contact.delete_success", id));
        } else {
            System.out.println("  [i] " + ui.msg("app.cancelled"));
        }
        ui.pause();
    }

    // 6. Danh sach Yeu thich & Thong ke nhom
    private static void handleFavoritesAndStats() {
        ui.printHeader(ui.msg("stats.title"));
        List<Contact> favs = contactManager.filterFavorites();
        System.out.println("  " + ui.msg("stats.fav_section"));
        ui.printContactTable(favs);

        Map<String, Integer> stats = contactManager.getGroupStatistics();
        ui.printGroupStatistics(stats, contactManager.getTotalCount(), favs.size());
        ui.pause();
    }

    // 7. Nhap / Xuat danh ba CSV
    private static void handleCsvImportExport() {
        while (true) {
            ui.printHeader(ui.msg("csv.title"));
            System.out.println("  " + ui.msg("csv.opt1"));
            System.out.println("  " + ui.msg("csv.opt2"));
            System.out.println("  " + ui.msg("csv.opt0"));
            System.out.println("--------------------------------------------------------------------------------");
            int sub = ui.readInt("  " + ui.msg("auth.choose"));

            if (sub == 1) {
                if (contactManager.getTotalCount() == 0) {
                    System.out.println("  [!] " + ui.msg("csv.export_empty"));
                } else {
                    try {
                        String path = contactManager.exportToCsv();
                        System.out.println("  [OK] " + ui.msgf("csv.export_success", path, contactManager.getTotalCount()));
                    } catch (Exception e) {
                        System.out.println("  [!] " + ui.msgf("csv.error", e.getMessage()));
                    }
                }
                ui.pause();
            } else if (sub == 2) {
                String defaultPath = contactManager.getDefaultExportPath();
                String path = ui.readLine("  " + ui.msgf("csv.import_prompt", defaultPath));
                if (path.isEmpty()) {
                    path = defaultPath;
                }
                try {
                    ContactManager.ImportResult res = contactManager.importFromCsv(path);
                    contactManager.sortContacts(configManager.getDefaultSort());
                    System.out.println("  [OK] " + ui.msgf("csv.import_result",
                            res.imported, res.skippedDuplicates, res.invalidRows));
                } catch (IllegalArgumentException e) {
                    System.out.println("  [!] " + ui.msgf("csv.import_not_found", path));
                } catch (Exception e) {
                    System.out.println("  [!] " + ui.msgf("csv.error", e.getMessage()));
                }
                ui.pause();
            } else if (sub == 0) {
                return;
            } else {
                System.out.println("  [!] " + ui.msg("app.invalid_choice"));
            }
        }
    }

    // 8. Cai dat (Ngon ngu, Sap xep mac dinh, Page Size)
    private static void handleSettings() {
        while (true) {
            ui.printHeader(ui.msg("settings.title"));
            System.out.println("  " + ui.msgf("settings.current",
                    configManager.getLanguage(),
                    configManager.getDefaultSort(),
                    configManager.getPageSize()));
            System.out.println("--------------------------------------------------------------------------------");
            System.out.println("  " + ui.msg("settings.opt1"));
            System.out.println("  " + ui.msg("settings.opt2"));
            System.out.println("  " + ui.msg("settings.opt3"));
            System.out.println("  " + ui.msg("settings.opt0"));
            System.out.println("--------------------------------------------------------------------------------");
            int sub = ui.readInt("  " + ui.msg("auth.choose"));

            if (sub == 1) {
                String l = ui.readLine("  " + ui.msg("settings.lang_prompt"));
                if (l.equals("1")) {
                    configManager.setLanguage("VI");
                    ui.loadLanguage("VI");
                    System.out.println("  [OK] " + ui.msg("settings.saved"));
                } else if (l.equals("2")) {
                    configManager.setLanguage("EN");
                    ui.loadLanguage("EN");
                    System.out.println("  [OK] " + ui.msg("settings.saved"));
                } else {
                    System.out.println("  [!] " + ui.msg("app.invalid_choice"));
                }
            } else if (sub == 2) {
                String s = ui.readLine("  " + ui.msg("settings.sort_prompt"));
                if (s.equals("1")) {
                    configManager.setDefaultSort("NAME_ASC");
                } else if (s.equals("2")) {
                    configManager.setDefaultSort("NAME_DESC");
                } else if (s.equals("3")) {
                    configManager.setDefaultSort("CREATED_DESC");
                } else {
                    System.out.println("  [!] " + ui.msg("app.invalid_choice"));
                    continue;
                }
                contactManager.sortContacts(configManager.getDefaultSort());
                System.out.println("  [OK] " + ui.msg("settings.saved"));
            } else if (sub == 3) {
                int ps = ui.readInt("  " + ui.msg("settings.page_prompt"));
                if (ps >= 5 && ps <= 50) {
                    configManager.setPageSize(ps);
                    System.out.println("  [OK] " + ui.msg("settings.saved"));
                } else {
                    System.out.println("  [!] " + ui.msg("app.invalid_choice"));
                }
            } else if (sub == 0) {
                return;
            } else {
                System.out.println("  [!] " + ui.msg("app.invalid_choice"));
            }
        }
    }
}
