package com.testcasegen.executor;

/**
 * Checker - So sánh output thực tế với expected output.
 * Hỗ trợ: exact match (bỏ qua khoảng trắng thừa)
 */
public class Checker {

    /**
     * So sánh 2 output.
     * Bỏ qua khoảng trắng đầu/cuối mỗi dòng và dòng trống thừa.
     */
    public boolean check(String expected, String actual) {
        if (expected == null && actual == null) return true;
        if (expected == null || actual == null) return false;

        String normalizedExpected = normalize(expected);
        String normalizedActual   = normalize(actual);
        return normalizedExpected.equals(normalizedActual);
    }

    /** Trả về "AC" hoặc "WA" */
    public String getVerdict(String expected, String actual) {
        return check(expected, actual) ? "AC" : "WA";
    }

    /**
     * Chuẩn hóa output:
     * - Trim từng dòng
     * - Bỏ dòng trống ở đầu và cuối
     * - Chuẩn hóa line ending về \n
     */
    private String normalize(String text) {
        if (text == null) return "";
        String[] lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n");
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append(line.trim()).append("\n");
        }
        return sb.toString().trim();
    }
}