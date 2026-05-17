package com.testcasegen.executor;

import com.testcasegen.model.TestCase;
import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.*;

/**
 * CodeExecutor - Biên dịch và chạy code Java tự động.
 * Verdict: AC / WA / TLE / CE / RE
 */
public class CodeExecutor {

    private final Checker checker = new Checker();

    // ═══════════════════════════════════════════════════════
    // CHẠY 1 TESTCASE
    // signature khớp với GUI: (javaCode, input, timeLimitSecs, testCase)
    // ═══════════════════════════════════════════════════════
    public void execute(String javaCode, String input, int timeLimitSecs, TestCase testCase) {
        testCase.input = input;
        File tempDir = null;
        try {
            tempDir = Files.createTempDirectory("tcgen_").toFile();

            String className = extractClassName(javaCode);
            if (className == null) {
                testCase.verdict = "CE";
                testCase.actualOutput = "Không tìm thấy 'public class' trong code.";
                return;
            }

            File javaFile = new File(tempDir, className + ".java");
            Files.writeString(javaFile.toPath(), javaCode);

            String compileError = compile(javaFile, tempDir);
            if (compileError != null) {
                testCase.verdict = "CE";
                testCase.actualOutput = compileError;
                return;
            }

            long start = System.currentTimeMillis();
            String output = run(className, tempDir, input, timeLimitSecs);
            testCase.runtimeMs = System.currentTimeMillis() - start;

            if (output == null) {
                testCase.verdict      = "TLE";
                testCase.actualOutput = "(Quá " + timeLimitSecs + "s)";
            } else if (output.startsWith("__RE__:")) {
                testCase.verdict      = "RE";
                testCase.actualOutput = output.replace("__RE__:", "").trim();
            } else {
                testCase.actualOutput = output;
                testCase.verdict      = checker.getVerdict(testCase.expectedOutput, output);
            }

        } catch (Exception e) {
            testCase.verdict      = "CE";
            testCase.actualOutput = "Lỗi hệ thống: " + e.getMessage();
        } finally {
            deleteDir(tempDir);
        }
    }

    // ═══════════════════════════════════════════════════════
    // CHẠY TOÀN BỘ TESTCASE
    // ═══════════════════════════════════════════════════════
    public void executeAll(String javaCode, List<TestCase> testCases, int timeLimitSecs) {
        for (int i = 0; i < testCases.size(); i++) {
            TestCase tc = testCases.get(i);
            System.out.printf("[Executor] TC%d/%d: %s%n", i+1, testCases.size(), tc.description);
            execute(javaCode, tc.input, timeLimitSecs, tc);
            System.out.printf("           → %s (%dms)%n", tc.verdict, tc.runtimeMs);
        }
    }

    // ═══════════════════════════════════════════════════════
    // COMPILE
    // ═══════════════════════════════════════════════════════
    private String compile(File javaFile, File workDir) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder("javac", javaFile.getAbsolutePath());
        pb.directory(workDir);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        String out = new String(p.getInputStream().readAllBytes());
        return p.waitFor() == 0 ? null : out;
    }

    // ═══════════════════════════════════════════════════════
    // RUN với timeout
    // ═══════════════════════════════════════════════════════
    private String run(String className, File workDir, String input, int timeLimitSecs)
            throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(
            "java", "-cp", workDir.getAbsolutePath(), className);
        pb.directory(workDir);
        Process p = pb.start();

        try (OutputStream stdin = p.getOutputStream()) {
            if (input != null && !input.isBlank())
                stdin.write(input.getBytes());
        }

        boolean finished = p.waitFor(timeLimitSecs, TimeUnit.SECONDS);
        if (!finished) { p.destroyForcibly(); return null; }

        String stdout = new String(p.getInputStream().readAllBytes()).trim();
        String stderr = new String(p.getErrorStream().readAllBytes()).trim();
        if (p.exitValue() != 0 && !stderr.isEmpty()) return "__RE__:" + stderr;
        return stdout;
    }

    // ═══════════════════════════════════════════════════════
    // TIỆN ÍCH
    // ═══════════════════════════════════════════════════════
    private String extractClassName(String javaCode) {
        Matcher m = Pattern.compile("public\\s+class\\s+(\\w+)").matcher(javaCode);
        return m.find() ? m.group(1) : null;
    }

    private void deleteDir(File dir) {
        if (dir == null || !dir.exists()) return;
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) {
            if (f.isDirectory()) deleteDir(f); else f.delete();
        }
        dir.delete();
    }

    // ═══════════════════════════════════════════════════════
    // TEST NHANH
    // ═══════════════════════════════════════════════════════
    public static void main(String[] args) {
        CodeExecutor ex = new CodeExecutor();

        String ac = """
            import java.util.Scanner;
            public class Solution {
                public static void main(String[] args) {
                    Scanner sc = new Scanner(System.in);
                    long a = sc.nextLong(), b = sc.nextLong();
                    System.out.println(a + b);
                }
            }""";

        String wa = """
            import java.util.Scanner;
            public class Solution {
                public static void main(String[] args) {
                    Scanner sc = new Scanner(System.in);
                    long a = sc.nextLong(), b = sc.nextLong();
                    System.out.println(a + b - 1);
                }
            }""";

        String tle = """
            import java.util.Scanner;
            public class Solution {
                public static void main(String[] args) {
                    Scanner sc = new Scanner(System.in);
                    int a = sc.nextInt(), b = sc.nextInt();
                    int sum = 0;
                    for (int i = 0; i < a; i++) sum++;
                    for (int i = 0; i < b; i++) sum++;
                    System.out.println(sum);
                }
            }""";

        TestCase t1 = new TestCase("3 5", "8", "nhỏ", "edge");
        TestCase t2 = new TestCase("1000000000 1000000000", "2000000000", "max", "stress");

        System.out.println("=== AC ===");
        ex.execute(ac, t1.input, 2, t1); System.out.println(t1.verdict + " " + t1.actualOutput);
        ex.execute(ac, t2.input, 2, t2); System.out.println(t2.verdict + " " + t2.actualOutput);

        t1 = new TestCase("3 5", "8", "nhỏ", "edge");
        System.out.println("=== WA ===");
        ex.execute(wa, t1.input, 2, t1); System.out.println(t1.verdict + " " + t1.actualOutput);

        t2 = new TestCase("1000000000 1000000000", "2000000000", "max", "stress");
        System.out.println("=== TLE ===");
        ex.execute(tle, t2.input, 2, t2); System.out.println(t2.verdict + " " + t2.actualOutput);
    }
}