package com.testcasegen.ai;

import com.google.gson.*;
import com.testcasegen.model.Problem;
import com.testcasegen.model.TestCase;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class ProblemAnalyzer {

    private final GeminiClient ai = new GeminiClient();

    // ── Phân tích từ text ─────────────────────────────────────────
    public Problem analyzeFromText(String text) throws IOException {
        return parseProblem(ai.askText(analyzePrompt(text), 800));
    }

    // ── Phân tích từ ảnh ─────────────────────────────────────────
    public Problem analyzeFromImage(File imageFile) throws IOException {
        String ocr = ai.ocrImage(imageFile);
        if (ocr == null || ocr.isBlank())
            throw new IOException("Khong trich duoc text tu anh. Thu anh ro hon hoac nhap text truc tiep.");
        pause(1500);
        Problem p = parseProblem(ai.askText(analyzePrompt(ocr), 800));
        p.ocrText = ocr;
        return p;
    }

    // ── Sinh testcase ─────────────────────────────────────────────
    public void generateTestCases(Problem p) throws IOException {
        pause(1500);

        String prompt =
            "You are a competitive programming expert. Generate testcases for the problem below.\n"
            + "CRITICAL: Return ONLY a valid JSON object. No explanation, no markdown, no extra text before or after the JSON.\n\n"
            + "PROBLEM:\n"
            + "- Title: " + p.title + "\n"
            + "- Input format: " + p.inputFormat + "\n"
            + "- Output format: " + p.outputFormat + "\n"
            + "- Constraints: " + p.constraints + "\n"
            + "- Type: " + p.problemType + "\n\n"
            + "Generate exactly 8 testcases:\n"
            + "- 2 edge cases (n=0, n=1, n=max, all same, etc.)\n"
            + "- 4 random cases (random values within constraints)\n"
            + "- 2 stress cases (n near max, worst case scenario)\n\n"
            + "IMPORTANT: The input and expectedOutput fields must contain the EXACT data.\n"
            + "Use \\n for newlines within input/output strings.\n\n"
            + "Return ONLY this JSON (no other text):\n"
            + "{\n"
            + "  \"testcases\": [\n"
            + "    {\n"
            + "      \"input\": \"the exact input data here\",\n"
            + "      \"expectedOutput\": \"the exact expected output here\",\n"
            + "      \"description\": \"brief description\",\n"
            + "      \"type\": \"edge\"\n"
            + "    }\n"
            + "  ]\n"
            + "}";

        String json = ai.askText(prompt, 3000);

        // Debug log
        System.out.println("[ProblemAnalyzer] Raw JSON (500): "
            + json.substring(0, Math.min(500, json.length())));

        p.testCases = parseTestCases(json);
        System.out.println("[ProblemAnalyzer] Parsed " + p.testCases.size() + " testcases");
    }

    // ── Sinh code mẫu ─────────────────────────────────────────────
    public void generateSampleCodes(Problem p) throws IOException {
        String sampleInput  = "";
        String sampleExpect = "";
        if (p.testCases != null && !p.testCases.isEmpty()) {
            sampleInput  = p.testCases.get(0).input;
            sampleExpect = p.testCases.get(0).expectedOutput;
        }

        pause(1500);
        p.acCode  = genCode(p, "AC",  2000, sampleInput, sampleExpect);
        pause(1500);
        p.waCode  = genCode(p, "WA",  1500, "", "");
        pause(1500);
        p.tleCode = genCode(p, "TLE", 1500, "", "");
    }

    // ── Nội bộ ────────────────────────────────────────────────────
    private String analyzePrompt(String text) {
        return "Phan tich de thi lap trinh IOI/ICPC sau. Tra JSON THUAN TUY, khong markdown.\n\n"
            + "DE BAI:\n" + text + "\n\n"
            + "CHI tra ve JSON nay (khong them text nao khac):\n"
            + "{\"title\":\"...\","
            + "\"inputFormat\":\"mo ta dinh dang input\","
            + "\"outputFormat\":\"mo ta dinh dang output\","
            + "\"constraints\":\"rang buoc vi du 1<=n<=100000\","
            + "\"problemType\":\"DP|Graph|Greedy|Math|String|Sorting|BFS|DFS|Other\","
            + "\"timeLimitSeconds\":2}";
    }

    private Problem parseProblem(String json) {
        Problem p = new Problem();
        try {
            // Tìm JSON object trong response (phòng khi AI thêm text trước/sau)
            json = extractJson(json);
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            p.title            = s(o, "title",            "Bai toan");
            p.inputFormat      = s(o, "inputFormat",      "");
            p.outputFormat     = s(o, "outputFormat",     "");
            p.constraints      = s(o, "constraints",      "");
            p.problemType      = s(o, "problemType",      "Other");
            p.timeLimitSeconds = o.has("timeLimitSeconds")
                               ? o.get("timeLimitSeconds").getAsInt() : 2;
        } catch (Exception e) {
            System.err.println("[WARN] Parse de that bai: " + e.getMessage());
            p.title = "Bai toan";
        }
        return p;
    }

    private List<TestCase> parseTestCases(String json) {
        List<TestCase> list = new ArrayList<>();
        try {
            // Tìm JSON object trong response
            json = extractJson(json);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("testcases");
            if (arr == null) {
                System.err.println("[WARN] Khong tim thay key 'testcases' trong JSON");
                return list;
            }
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                TestCase tc = new TestCase();
                tc.input          = s(o, "input",          "");
                tc.expectedOutput = s(o, "expectedOutput", "");
                tc.description    = s(o, "description",    "");
                tc.type           = s(o, "type",           "random");
                // Chuyển \n literal thành newline thật
                tc.input          = tc.input.replace("\\n", "\n");
                tc.expectedOutput = tc.expectedOutput.replace("\\n", "\n");
                if (!tc.input.isEmpty()) list.add(tc);
            }
        } catch (Exception e) {
            System.err.println("[WARN] Parse testcase that bai: " + e.getMessage());
        }
        return list;
    }

    /**
     * Trích xuất JSON object đầu tiên từ chuỗi text.
     * Giải quyết trường hợp AI thêm text trước/sau JSON.
     */
    private String extractJson(String text) {
        if (text == null) return "{}";
        text = text.trim();
        // Nếu bắt đầu bằng { thì đã đúng
        if (text.startsWith("{")) return text;
        // Tìm { đầu tiên
        int start = text.indexOf('{');
        if (start < 0) return "{}";
        // Tìm } cuối cùng tương ứng
        int depth = 0, end = -1;
        for (int i = start; i < text.length(); i++) {
            if (text.charAt(i) == '{') depth++;
            else if (text.charAt(i) == '}') {
                depth--;
                if (depth == 0) { end = i; break; }
            }
        }
        return end > 0 ? text.substring(start, end + 1) : text.substring(start);
    }

    private String genCode(Problem p, String type, int maxTokens,
                           String sampleInput, String sampleExpect) throws IOException {
        String desc = switch (type) {
            case "AC"  -> "Write a CORRECT and EFFICIENT Java solution (Accepted).";
            case "WA"  -> "Write a Java solution that looks correct but gives WRONG ANSWER on edge cases. Must compile.";
            case "TLE" -> "Write a Java solution that gives correct output but is TOO SLOW (O(n^2)). Must compile.";
            default    -> "";
        };

        String exampleHint = "";
        if (!sampleInput.isBlank() && !sampleExpect.isBlank()) {
            exampleHint = "\nEXAMPLE:\n  Input:  " + sampleInput.replace("\n", " | ")
                        + "\n  Output: " + sampleExpect;
        }

        String basePrompt = desc
            + "\n\nPROBLEM: " + p.title
            + "\nInput format: " + p.inputFormat
            + "\nOutput format: " + p.outputFormat
            + "\nConstraints: " + p.constraints
            + exampleHint
            + "\n\nSTRICT REQUIREMENTS:"
            + "\n- Output ONLY raw Java code, NO markdown, NO explanation"
            + "\n- Class name MUST be exactly 'Solution'"
            + "\n- First line MUST be: import java.util.Scanner;"
            + "\n- Use Scanner to read input, System.out.println to print output"
            + "\n- DO NOT print placeholder text like 'Hello World'";

        String code = cleanCode(ai.askText(basePrompt, maxTokens));

        for (int attempt = 1; attempt <= 3; attempt++) {
            String ceError = tryCompile(code);
            if (ceError != null) {
                System.err.println("[genCode] " + type + " attempt " + attempt + " CE");
                if (attempt == 3) break;
                pause(1500);
                code = cleanCode(ai.askText(
                    "Fix this Java compilation error.\n\nERROR:\n" + ceError
                    + "\n\nBROKEN CODE:\n" + code
                    + "\n\nReturn ONLY fixed Java code. Class 'Solution', import java.util.Scanner.",
                    maxTokens));
                continue;
            }

            if ("AC".equals(type) && !sampleInput.isBlank()) {
                String actual = tryRun(code, sampleInput);
                boolean isPlaceholder = actual == null || actual.isBlank()
                    || actual.toLowerCase().contains("hello")
                    || actual.toLowerCase().contains("world");
                if (isPlaceholder) {
                    if (attempt == 3) break;
                    pause(1500);
                    code = cleanCode(ai.askText(
                        "Your solution printed '" + actual + "' which is WRONG.\n"
                        + "PROBLEM: " + p.title
                        + "\nInput: " + p.inputFormat
                        + "\nOutput: " + p.outputFormat
                        + "\nConstraints: " + p.constraints
                        + "\nFor input [" + sampleInput + "] expected: " + sampleExpect
                        + "\n\nWrite a CORRECT solution. Return ONLY Java code. Class 'Solution'.",
                        maxTokens));
                    continue;
                }
            }
            break;
        }
        return code;
    }

    private String cleanCode(String raw) {
        if (raw == null) return "";
        raw = raw.trim();
        if (raw.startsWith("```"))
            raw = raw.replaceAll("(?s)```[a-zA-Z]*\n?", "").replace("```", "").trim();
        return raw;
    }

    private String tryCompile(String code) {
        if (code == null || code.isBlank()) return "Code rong";
        File tempDir = null;
        try {
            tempDir = java.nio.file.Files.createTempDirectory("tcgen_chk_").toFile();
            File f = new File(tempDir, "Solution.java");
            java.nio.file.Files.writeString(f.toPath(), code);
            ProcessBuilder pb = new ProcessBuilder("javac", f.getAbsolutePath());
            pb.directory(tempDir);
            pb.redirectErrorStream(true);
            Process proc = pb.start();
            String err = new String(proc.getInputStream().readAllBytes());
            return proc.waitFor() == 0 ? null : err.trim();
        } catch (Exception e) {
            return e.getMessage();
        } finally {
            deleteDir(tempDir);
        }
    }

    private String tryRun(String code, String input) {
        File tempDir = null;
        try {
            tempDir = java.nio.file.Files.createTempDirectory("tcgen_run_").toFile();
            File f = new File(tempDir, "Solution.java");
            java.nio.file.Files.writeString(f.toPath(), code);
            ProcessBuilder cPb = new ProcessBuilder("javac", f.getAbsolutePath());
            cPb.directory(tempDir).redirectErrorStream(true);
            if (cPb.start().waitFor() != 0) return null;
            ProcessBuilder rPb = new ProcessBuilder("java", "-cp",
                tempDir.getAbsolutePath(), "Solution");
            rPb.directory(tempDir);
            Process rProc = rPb.start();
            try (OutputStream stdin = rProc.getOutputStream()) {
                stdin.write(input.getBytes());
            }
            boolean done = rProc.waitFor(5, TimeUnit.SECONDS);
            if (!done) { rProc.destroyForcibly(); return null; }
            return new String(rProc.getInputStream().readAllBytes()).trim();
        } catch (Exception e) {
            return null;
        } finally {
            deleteDir(tempDir);
        }
    }

    private void deleteDir(File dir) {
        if (dir == null || !dir.exists()) return;
        File[] files = dir.listFiles();
        if (files != null) for (File fi : files) fi.delete();
        dir.delete();
    }

    private static void pause(long ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private String s(JsonObject o, String k, String def) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : def;
    }
}
