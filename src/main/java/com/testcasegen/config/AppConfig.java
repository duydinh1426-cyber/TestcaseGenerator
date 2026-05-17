package com.testcasegen.config;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

/**
 * AppConfig — Quản lý cấu hình ứng dụng.
 *
 * File config được lưu tại:
 *   - Cùng thư mục với JAR: config.properties   (ưu tiên 1)
 *   - Thư mục home:         ~/.testcasegen/config.properties (ưu tiên 2)
 *
 * Các key được hỗ trợ:
 *   groq.api.key     — Groq API key
 *   groq.model       — Tên model (mặc định: llama-3.3-70b-versatile)
 *   groq.max.tokens  — Max tokens mỗi lần gọi (mặc định: 8192)
 *   executor.timeout — Timeout biên dịch/chạy mặc định (giây, mặc định: 2)
 */
public class AppConfig {

    // ── Tên file config ──────────────────────────────────────────
    public static final String CONFIG_FILE_NAME = "config.properties";

    // ── Tên các key ──────────────────────────────────────────────
    public static final String KEY_API_KEY       = "groq.api.key";
    public static final String KEY_MODEL         = "groq.model";
    public static final String KEY_MAX_TOKENS    = "groq.max.tokens";
    public static final String KEY_EXEC_TIMEOUT  = "executor.timeout";

    // ── Giá trị mặc định ─────────────────────────────────────────
    private static final String DEFAULT_MODEL        = "llama-3.3-70b-versatile";
    private static final String DEFAULT_MAX_TOKENS   = "3000";
    private static final String DEFAULT_EXEC_TIMEOUT = "2";

    // ── Singleton ────────────────────────────────────────────────
    private static AppConfig instance;

    private final Properties props = new Properties();
    private final Path configPath;

    // ─────────────────────────────────────────────────────────────

    private AppConfig() {
        configPath = resolveConfigPath();
        load();
    }

    /** Lấy singleton instance. */
    public static synchronized AppConfig getInstance() {
        if (instance == null) instance = new AppConfig();
        return instance;
    }

    // ═══════════════════════════════════════════════════════
    // ĐỌC GIÁ TRỊ
    // ═══════════════════════════════════════════════════════

    /** Trả về Groq API key. Rỗng nếu chưa cấu hình. */
    public String getApiKey() {
        return props.getProperty(KEY_API_KEY, "").trim();
    }

    /** Trả về tên model. */
    public String getModel() {
        return props.getProperty(KEY_MODEL, DEFAULT_MODEL).trim();
    }

    /** Trả về max tokens. */
    public int getMaxTokens() {
        try { return Integer.parseInt(props.getProperty(KEY_MAX_TOKENS, DEFAULT_MAX_TOKENS).trim()); }
        catch (NumberFormatException e) { return 8192; }
    }

    /** Trả về timeout mặc định (giây). */
    public int getExecutorTimeout() {
        try { return Integer.parseInt(props.getProperty(KEY_EXEC_TIMEOUT, DEFAULT_EXEC_TIMEOUT).trim()); }
        catch (NumberFormatException e) { return 2; }
    }

    /** Kiểm tra đã có API key hợp lệ chưa. */
    public boolean hasApiKey() {
        return !getApiKey().isEmpty();
    }

    /** Trả về đường dẫn file config (để hiển thị cho user). */
    public String getConfigFilePath() {
        return configPath.toAbsolutePath().toString();
    }

    // ═══════════════════════════════════════════════════════
    // GHI GIÁ TRỊ
    // ═══════════════════════════════════════════════════════

    /** Lưu API key vào file config. */
    public void setApiKey(String key) {
        props.setProperty(KEY_API_KEY, key.trim());
        save();
    }

    /** Lưu tên model vào file config. */
    public void setModel(String model) {
        props.setProperty(KEY_MODEL, model.trim());
        save();
    }

    /** Lưu một property bất kỳ. */
    public void set(String key, String value) {
        props.setProperty(key, value.trim());
        save();
    }

    // ═══════════════════════════════════════════════════════
    // NỘI BỘ
    // ═══════════════════════════════════════════════════════

    /** Tải config từ file (nếu có). */
    private void load() {
        // Set giá trị mặc định trước
        props.setProperty(KEY_MODEL,        DEFAULT_MODEL);
        props.setProperty(KEY_MAX_TOKENS,   DEFAULT_MAX_TOKENS);
        props.setProperty(KEY_EXEC_TIMEOUT, DEFAULT_EXEC_TIMEOUT);

        if (!Files.exists(configPath)) {
            System.out.println("[Config] Chưa có file config: " + configPath);
            System.out.println("[Config] Sẽ tạo file mới khi lưu.");
            return;
        }

        try (InputStream in = Files.newInputStream(configPath)) {
            props.load(in);
            System.out.println("[Config] Đã tải: " + configPath);
        } catch (IOException e) {
            System.err.println("[Config] Lỗi đọc config: " + e.getMessage());
        }
    }

    /** Ghi config ra file. */
    private void save() {
        try {
            Files.createDirectories(configPath.getParent());
            try (OutputStream out = Files.newOutputStream(configPath)) {
                props.store(out,
                    "Testcase Generator - IOI/ICPC\n" +
                    "# Lấy Groq API key miễn phí tại: https://console.groq.com\n" +
                    "# KHÔNG commit file này lên Git!\n" +
                    "# Thêm config.properties vào .gitignore");
            }
            System.out.println("[Config] Đã lưu: " + configPath);
        } catch (IOException e) {
            System.err.println("[Config] Lỗi ghi config: " + e.getMessage());
        }
    }

    /**
     * Xác định vị trí file config theo thứ tự ưu tiên:
     *  1. Cùng thư mục với JAR đang chạy
     *  2. ~/.testcasegen/config.properties
     */
    private Path resolveConfigPath() {
        // Thử thư mục của JAR / working directory
        try {
            Path jarDir = Path.of(
                AppConfig.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI()
            ).getParent();
            if (jarDir != null && Files.isWritable(jarDir)) {
                return jarDir.resolve(CONFIG_FILE_NAME);
            }
        } catch (Exception ignored) {}

        // Fallback: ~/.testcasegen/config.properties
        return Path.of(System.getProperty("user.home"), ".testcasegen", CONFIG_FILE_NAME);
    }

    // ═══════════════════════════════════════════════════════
    // TẠO FILE CONFIG MẪU (dùng khi cần reset)
    // ═══════════════════════════════════════════════════════

    /**
     * Tạo file config mẫu với hướng dẫn.
     * Gọi khi user nhấn "Tạo config mẫu".
     */
    public static void createSampleConfig(Path targetPath) throws IOException {
        String sample =
            "# ============================================================\n" +
            "# Testcase Generator - File cấu hình\n" +
            "# ============================================================\n" +
            "#\n" +
            "# 1. Đăng ký tài khoản tại: https://console.groq.com\n" +
            "# 2. Tạo API key mới (miễn phí)\n" +
            "# 3. Dán key vào dòng groq.api.key bên dưới\n" +
            "# 4. Lưu file và khởi động lại ứng dụng\n" +
            "#\n" +
            "# CẢNH BÁO: Không chia sẻ file này! Thêm vào .gitignore!\n" +
            "# ============================================================\n\n" +
            "# [BẮT BUỘC] Groq API Key\n" +
            "groq.api.key=\n\n" +
            "# [Tùy chọn] Model AI sử dụng\n" +
            "# Các model miễn phí: llama-3.3-70b-versatile, llama-3.1-8b-instant\n" +
            "# Model vision (cho ảnh): meta-llama/llama-4-scout-17b-16e-instruct\n" +
            "groq.model=llama-3.3-70b-versatile\n\n" +
            "# [Tùy chọn] Số token tối đa mỗi lần gọi API\n" +
            "groq.max.tokens=8192\n\n" +
            "# [Tùy chọn] Timeout chạy code (giây)\n" +
            "executor.timeout=2\n";

        Files.createDirectories(targetPath.getParent());
        Files.writeString(targetPath, sample);
    }
}