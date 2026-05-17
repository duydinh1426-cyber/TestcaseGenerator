package com.testcasegen.model;

import java.util.List;
import java.util.ArrayList;

public class Problem {
    public String title;
    public String statement;
    public String inputFormat;
    public String outputFormat;
    public String constraints;
    public String problemType;
    public int timeLimitSeconds;
    public List<TestCase> testCases = new ArrayList<>();
    public String acCode;
    public String waCode;
    public String tleCode;
    /** Text thô từ OCR (khi phân tích từ ảnh) — dùng để debug. */
    public String ocrText;

    public Problem() {
        this.timeLimitSeconds = 2;
    }
}