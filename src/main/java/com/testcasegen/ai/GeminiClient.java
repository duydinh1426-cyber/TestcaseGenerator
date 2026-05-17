package com.testcasegen.ai;

import com.google.gson.*;
import com.testcasegen.config.AppConfig;
import okhttp3.*;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * GeminiClient — Gọi Groq API cho text và ảnh.
 *
 * Luồng ảnh (2 bước):
 *   Ảnh → tiền xử lý (resize + contrast) → OCR (vision model) → text → phân tích đề (text model)
 */
public class GeminiClient {

    private static final String GROQ_URL     = "https://api.groq.com/openai/v1/chat/completions";
    private static final String VISION_MODEL = "meta-llama/llama-4-scout-17b-16e-instruct";
    private static final int    MAX_RETRY    = 3;

    private final OkHttpClient http = new OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build();

    // ── Text ──────────────────────────────────────────────────────
    public String askText(String prompt) throws IOException {
        return askText(prompt, getMaxTokens());
    }

    public String askText(String prompt, int maxTokens) throws IOException {
        JsonObject body = new JsonObject();
        body.addProperty("model",       getModel());
        body.addProperty("max_tokens",  maxTokens);
        body.addProperty("temperature", 0.2);

        JsonArray msgs = new JsonArray();
        JsonObject sys = new JsonObject();
        sys.addProperty("role", "system");
        sys.addProperty("content", "Ban la chuyen gia lap trinh thi dau IOI/ICPC. "
            + "Khi tra ve JSON, chi tra JSON THUAN TUY, khong markdown.");
        msgs.add(sys);
        JsonObject usr = new JsonObject();
        usr.addProperty("role", "user");
        usr.addProperty("content", prompt);
        msgs.add(usr);
        body.add("messages", msgs);

        return call(body.toString());
    }

    // ── Ảnh (2 bước) ─────────────────────────────────────────────
    /**
     * Bước 1: Vision model OCR ảnh → text thô.
     * Bước 2: Gọi askText() để phân tích text thô → JSON đề bài.
     * Trả về text thô từ OCR (ProblemAnalyzer sẽ gọi askText tiếp).
     */
    public String ocrImage(File imageFile) throws IOException {
        String base64 = prepareImage(imageFile); // prepareImage luôn encode ra JPEG

        JsonObject body = new JsonObject();
        body.addProperty("model",       VISION_MODEL);
        body.addProperty("max_tokens",  2048); // giới hạn để tránh rate limit
        body.addProperty("temperature", 0.1);

        JsonArray msgs = new JsonArray();
        JsonObject msg = new JsonObject();
        msg.addProperty("role", "user");

        JsonArray content = new JsonArray();

        JsonObject txt = new JsonObject();
        txt.addProperty("type", "text");
        txt.addProperty("text",
            "Extract ALL text from this competitive programming problem image EXACTLY as written. "
            + "Preserve structure. Output ONLY the extracted text, nothing else.");
        content.add(txt);

        JsonObject img = new JsonObject();
        img.addProperty("type", "image_url");
        JsonObject url = new JsonObject();
        url.addProperty("url", "data:image/jpeg;base64," + base64); // luôn jpeg
        img.add("image_url", url);
        content.add(img);

        msg.add("content", content);
        msgs.add(msg);
        body.add("messages", msgs);

        return call(body.toString());
    }

    // ── Tiền xử lý ảnh (resize + contrast) ─────────────────────
    private String prepareImage(File f) throws IOException {
        BufferedImage img = ImageIO.read(f);
        if (img == null) throw new IOException("Không đọc được ảnh: " + f.getName());

        // Resize về tối đa 1600px cạnh dài
        int w = img.getWidth(), h = img.getHeight();
        int max = Math.max(w, h);
        if (max > 1600) {
            double s = 1600.0 / max;
            int nw = (int)(w * s), nh = (int)(h * s);
            BufferedImage r = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = r.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                               RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(img, 0, 0, nw, nh, null);
            g.dispose();
            img = r;
        }

        // Auto contrast: kéo dãn histogram đơn giản
        img = autoContrast(img);

        // Encode JPEG
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(toRGB(img), "jpeg", bos);
        return Base64.getEncoder().encodeToString(bos.toByteArray());
    }

    private BufferedImage autoContrast(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        int lo = 255, hi = 0;
        for (int y = 0; y < h; y += 4) {
            for (int x = 0; x < w; x += 4) {
                int rgb = img.getRGB(x, y);
                int lum = ((rgb>>16)&0xFF)*3 + ((rgb>>8)&0xFF)*6 + (rgb&0xFF);
                lum /= 10;
                if (lum < lo) lo = lum;
                if (lum > hi) hi = lum;
            }
        }
        if (hi - lo < 50) return img; // contrast đã tốt
        double scale = 255.0 / (hi - lo);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int rgb = img.getRGB(x, y);
            int r = clamp((int)((((rgb>>16)&0xFF) - lo) * scale));
            int g = clamp((int)((((rgb>> 8)&0xFF) - lo) * scale));
            int b = clamp((int)((( rgb     &0xFF) - lo) * scale));
            out.setRGB(x, y, (r<<16)|(g<<8)|b);
        }
        return out;
    }

    private int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    private BufferedImage toRGB(BufferedImage img) {
        if (img.getType() == BufferedImage.TYPE_INT_RGB) return img;
        BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(),
                                              BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setBackground(Color.WHITE);
        g.clearRect(0, 0, out.getWidth(), out.getHeight());
        g.drawImage(img, 0, 0, null);
        g.dispose();
        return out;
    }

    // ── HTTP + retry ──────────────────────────────────────────────
    private String call(String json) throws IOException {
        IOException last = null;
        for (int i = 1; i <= MAX_RETRY; i++) {
            try {
                Request req = new Request.Builder()
                    .url(GROQ_URL)
                    .header("Authorization", "Bearer " + apiKey())
                    .post(RequestBody.create(json,
                          MediaType.get("application/json; charset=utf-8")))
                    .build();
                try (Response resp = http.newCall(req).execute()) {
                    String body = resp.body() != null ? resp.body().string() : "";
                    if (resp.code() == 429 || resp.code() >= 500) {
                        if (i < MAX_RETRY) { sleep(i * 5000L); continue; }
                        throw new IOException("API lỗi " + resp.code() + ": " + extractError(body));
                    }
                    if (!resp.isSuccessful())
                        throw new IOException("API lỗi " + resp.code() + ": " + extractError(body));
                    return parse(body);
                }
            } catch (IOException e) {
                last = e;
                if (i < MAX_RETRY) sleep(3000);
            }
        }
        throw last;
    }

    private String parse(String raw) throws IOException {
        try {
            JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
            if (root.has("error"))
                throw new IOException(root.getAsJsonObject("error").get("message").getAsString());
            String text = root.getAsJsonArray("choices").get(0).getAsJsonObject()
                .getAsJsonObject("message").get("content").getAsString().trim();
            if (text.startsWith("```"))
                text = text.replaceAll("(?s)```[a-zA-Z]*\\n?", "").replace("```", "").trim();
            return text;
        } catch (JsonParseException e) {
            throw new IOException("Parse lỗi: " + e.getMessage());
        }
    }

    private String extractError(String body) {
        try {
            JsonObject root = JsonParser.parseString(body).getAsJsonObject();
            if (root.has("error")) {
                JsonObject err = root.getAsJsonObject("error");
                return err.has("message") ? err.get("message").getAsString() : body;
            }
        } catch (Exception ignored) {}
        return body.length() > 300 ? body.substring(0, 300) : body;
    }

    private String apiKey() throws IOException {
        AppConfig cfg = AppConfig.getInstance();
        if (!cfg.hasApiKey()) throw new IOException(
            "Chưa có API key!\nVào tab [⚙ Cài đặt] để nhập key từ console.groq.com");
        return cfg.getApiKey();
    }

    private String getModel()     { return AppConfig.getInstance().getModel(); }
    private int    getMaxTokens() { return AppConfig.getInstance().getMaxTokens(); }
    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}