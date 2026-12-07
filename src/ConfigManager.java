import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Quan ly doc va ghi tep cau hinh config/settings.cfg duoi dang key=value.
 */
public class ConfigManager {
    public static final String CONFIG_PATH = "config/settings.cfg";
    public static final String DEFAULT_LANG = "VI";
    public static final String DEFAULT_SORT = "NAME_ASC";
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final boolean DEFAULT_AUTO_BACKUP = true;

    private final Map<String, String> settings = new LinkedHashMap<>();

    public ConfigManager() {
        setDefaults();
        loadConfig();
    }

    private void setDefaults() {
        settings.put("language", DEFAULT_LANG);
        settings.put("default_sort", DEFAULT_SORT);
        settings.put("page_size", String.valueOf(DEFAULT_PAGE_SIZE));
        settings.put("auto_backup", String.valueOf(DEFAULT_AUTO_BACKUP));
    }

    public void loadConfig() {
        File file = new File(CONFIG_PATH);
        if (!file.exists()) {
            saveConfig();
            return;
        }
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
                    String value = line.substring(idx + 1).trim();
                    settings.put(key, value);
                }
            }
        } catch (IOException e) {
            setDefaults();
        }
        validateSettings();
    }

    private void validateSettings() {
        String lang = settings.getOrDefault("language", DEFAULT_LANG).toUpperCase();
        if (!lang.equals("VI") && !lang.equals("EN")) {
            lang = DEFAULT_LANG;
        }
        settings.put("language", lang);

        String sort = settings.getOrDefault("default_sort", DEFAULT_SORT).toUpperCase();
        if (!sort.equals("NAME_ASC") && !sort.equals("NAME_DESC") && !sort.equals("CREATED_DESC")) {
            sort = DEFAULT_SORT;
        }
        settings.put("default_sort", sort);

        try {
            int ps = Integer.parseInt(settings.getOrDefault("page_size", String.valueOf(DEFAULT_PAGE_SIZE)));
            if (ps < 5 || ps > 50) {
                ps = DEFAULT_PAGE_SIZE;
            }
            settings.put("page_size", String.valueOf(ps));
        } catch (NumberFormatException e) {
            settings.put("page_size", String.valueOf(DEFAULT_PAGE_SIZE));
        }
    }

    public void saveConfig() {
        File file = new File(CONFIG_PATH);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write("# Cau hinh he thong So danh ba Console (Nhom 22 - D19CNPM5)");
            writer.newLine();
            for (Map.Entry<String, String> entry : settings.entrySet()) {
                writer.write(entry.getKey() + "=" + entry.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Khong the luu tep cau hinh: " + e.getMessage());
        }
    }

    public String getLanguage() {
        return settings.getOrDefault("language", DEFAULT_LANG);
    }

    public void setLanguage(String language) {
        if (language != null && (language.equalsIgnoreCase("VI") || language.equalsIgnoreCase("EN"))) {
            settings.put("language", language.toUpperCase());
            saveConfig();
        }
    }

    public String getDefaultSort() {
        return settings.getOrDefault("default_sort", DEFAULT_SORT);
    }

    public void setDefaultSort(String sortMode) {
        if (sortMode != null && (sortMode.equals("NAME_ASC") || sortMode.equals("NAME_DESC") || sortMode.equals("CREATED_DESC"))) {
            settings.put("default_sort", sortMode);
            saveConfig();
        }
    }

    public int getPageSize() {
        try {
            return Integer.parseInt(settings.getOrDefault("page_size", String.valueOf(DEFAULT_PAGE_SIZE)));
        } catch (NumberFormatException e) {
            return DEFAULT_PAGE_SIZE;
        }
    }

    public void setPageSize(int pageSize) {
        if (pageSize >= 5 && pageSize <= 50) {
            settings.put("page_size", String.valueOf(pageSize));
            saveConfig();
        }
    }

    public boolean isAutoBackup() {
        return Boolean.parseBoolean(settings.getOrDefault("auto_backup", "true"));
    }
}
