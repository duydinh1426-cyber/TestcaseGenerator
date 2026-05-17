package com.testcasegen.report;

import com.testcasegen.model.Problem;
import com.testcasegen.model.TestCase;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ReportGenerator - Sinh báo cáo HTML từ kết quả chạy testcase.
 */
public class ReportGenerator {

    public void generate(Problem problem, String outputPath) throws IOException {
        String html = buildHtml(problem);
        Files.writeString(Path.of(outputPath), html);
        System.out.println("[Report] Đã xuất: " + outputPath);
    }

    private String buildHtml(Problem problem) {
        long ac  = problem.testCases.stream().filter(t -> "AC".equals(t.verdict)).count();
        long wa  = problem.testCases.stream().filter(t -> "WA".equals(t.verdict)).count();
        long tle = problem.testCases.stream().filter(t -> "TLE".equals(t.verdict)).count();
        long ce  = problem.testCases.stream().filter(t -> "CE".equals(t.verdict)).count();
        int  total = problem.testCases.size();
        int  passRate = total > 0 ? (int)(ac * 100 / total) : 0;
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));

        StringBuilder rows = new StringBuilder();
        for (int i = 0; i < problem.testCases.size(); i++) {
            TestCase tc = problem.testCases.get(i);
            String verdict = tc.verdict != null ? tc.verdict : "—";
            String badgeClass = switch (verdict) {
                case "AC"  -> "ac";
                case "WA"  -> "wa";
                case "TLE" -> "tle";
                case "CE"  -> "ce";
                default    -> "na";
            };
            rows.append(String.format("""
                <tr>
                  <td>%d</td>
                  <td><span class="badge %s">%s</span></td>
                  <td>%s</td>
                  <td><pre>%s</pre></td>
                  <td><pre>%s</pre></td>
                  <td><pre>%s</pre></td>
                  <td>%s ms</td>
                </tr>
                """,
                i + 1,
                badgeClass, verdict,
                esc(tc.type),
                esc(tc.input),
                esc(tc.expectedOutput),
                esc(tc.actualOutput),
                tc.runtimeMs > 0 ? tc.runtimeMs : "—"
            ));
        }

        return """
            <!DOCTYPE html>
            <html lang="vi">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>Báo cáo Testcase — """ + esc(problem.title) + """
            </title>
              <style>
                * { box-sizing: border-box; margin: 0; padding: 0; }
                body { font-family: 'Segoe UI', sans-serif; background: #f0f2f5; color: #222; }
                .container { max-width: 1100px; margin: 32px auto; padding: 0 16px; }

                /* Header */
                .header { background: linear-gradient(135deg,#1a1a2e,#16213e);
                          color:#fff; border-radius:12px; padding:28px 32px; margin-bottom:24px; }
                .header h1 { font-size:26px; margin-bottom:6px; }
                .header .meta { font-size:13px; color:#adb5bd; margin-top:4px; }

                /* Stats cards */
                .stats { display:grid; grid-template-columns:repeat(5,1fr); gap:14px; margin-bottom:24px; }
                .stat-card { background:#fff; border-radius:10px; padding:16px 20px;
                             box-shadow:0 2px 8px rgba(0,0,0,.08); text-align:center; }
                .stat-card .num { font-size:32px; font-weight:700; }
                .stat-card .lbl { font-size:12px; color:#666; margin-top:4px; }
                .stat-card.total .num { color:#3498db; }
                .stat-card.ac    .num { color:#27ae60; }
                .stat-card.wa    .num { color:#e74c3c; }
                .stat-card.tle   .num { color:#f39c12; }
                .stat-card.ce    .num { color:#8e44ad; }

                /* Progress bar */
                .progress-wrap { background:#fff; border-radius:10px; padding:16px 20px;
                                 margin-bottom:24px; box-shadow:0 2px 8px rgba(0,0,0,.08); }
                .progress-wrap .label { font-size:13px; color:#555; margin-bottom:8px; }
                .progress-bar { background:#e9ecef; border-radius:999px; height:18px; overflow:hidden; }
                .progress-fill { height:100%; border-radius:999px;
                                 background:linear-gradient(90deg,#27ae60,#2ecc71);
                                 transition:width .4s; display:flex; align-items:center;
                                 justify-content:center; font-size:11px; color:#fff; font-weight:600; }

                /* Info section */
                .info-grid { display:grid; grid-template-columns:1fr 1fr; gap:14px; margin-bottom:24px; }
                .info-box { background:#fff; border-radius:10px; padding:16px 20px;
                            box-shadow:0 2px 8px rgba(0,0,0,.08); }
                .info-box h3 { font-size:13px; color:#888; margin-bottom:8px; text-transform:uppercase; }
                .info-box p { font-size:14px; color:#333; }

                /* Table */
                .table-wrap { background:#fff; border-radius:10px; overflow:hidden;
                              box-shadow:0 2px 8px rgba(0,0,0,.08); margin-bottom:24px; }
                .table-wrap h2 { padding:16px 20px; font-size:16px; border-bottom:1px solid #eee; }
                table { width:100%; border-collapse:collapse; font-size:13px; }
                th { background:#f8f9fa; padding:10px 12px; text-align:left;
                     font-weight:600; color:#555; border-bottom:2px solid #dee2e6; }
                td { padding:10px 12px; border-bottom:1px solid #f0f0f0; vertical-align:top; }
                tr:hover td { background:#fafbfc; }
                pre { font-family:'Consolas',monospace; font-size:12px; white-space:pre-wrap;
                      word-break:break-all; max-height:80px; overflow-y:auto;
                      background:#f8f9fa; padding:4px 6px; border-radius:4px; margin:0; }

                /* Badges */
                .badge { display:inline-block; padding:3px 10px; border-radius:999px;
                         font-weight:700; font-size:12px; }
                .badge.ac  { background:#d4edda; color:#27ae60; }
                .badge.wa  { background:#f8d7da; color:#e74c3c; }
                .badge.tle { background:#fff3cd; color:#e67e22; }
                .badge.ce  { background:#e8d5f5; color:#8e44ad; }
                .badge.na  { background:#e9ecef; color:#888; }

                /* Code section */
                .code-section { background:#fff; border-radius:10px;
                                box-shadow:0 2px 8px rgba(0,0,0,.08); margin-bottom:24px; overflow:hidden; }
                .code-section h2 { padding:16px 20px; font-size:16px; border-bottom:1px solid #eee; }
                .code-tabs { display:flex; gap:0; border-bottom:1px solid #eee; }
                .code-tab { padding:10px 20px; font-size:13px; font-weight:600;
                            cursor:pointer; border:none; background:none; }
                .code-tab.ac  { color:#27ae60; border-bottom:3px solid #27ae60; }
                .code-tab.wa  { color:#e74c3c; }
                .code-tab.tle { color:#e67e22; }
                .code-block { padding:16px 20px; }
                .code-block pre { background:#1e1e2e; color:#cdd6f4; padding:16px;
                                  border-radius:8px; font-size:12px; overflow-x:auto;
                                  max-height:300px; white-space:pre; }

                /* Footer */
                .footer { text-align:center; font-size:12px; color:#aaa; padding:16px 0; }
              </style>
            </head>
            <body>
            <div class="container">

              <!-- Header -->
              <div class="header">
                <h1>📊 Báo cáo Testcase</h1>
                <div style="font-size:20px;font-weight:600;margin-top:4px;">""" + esc(problem.title) + """
            </div>
                <div class="meta">Loại bài: """ + esc(problem.problemType) + " &nbsp;|&nbsp; Constraints: " + esc(problem.constraints) + " &nbsp;|&nbsp; Time limit: " + problem.timeLimitSeconds + """
            s &nbsp;|&nbsp; Xuất lúc: """ + now + """
            </div>
              </div>

              <!-- Stats -->
              <div class="stats">
                <div class="stat-card total">
                  <div class="num">""" + total + """
            </div><div class="lbl">Tổng testcase</div></div>
                <div class="stat-card ac">
                  <div class="num">""" + ac + """
            </div><div class="lbl">Accepted</div></div>
                <div class="stat-card wa">
                  <div class="num">""" + wa + """
            </div><div class="lbl">Wrong Answer</div></div>
                <div class="stat-card tle">
                  <div class="num">""" + tle + """
            </div><div class="lbl">Time Limit</div></div>
                <div class="stat-card ce">
                  <div class="num">""" + ce + """
            </div><div class="lbl">Compile Error</div></div>
              </div>

              <!-- Progress -->
              <div class="progress-wrap">
                <div class="label">Tỉ lệ AC: """ + ac + "/" + total + " (" + passRate + """
            %)</div>
                <div class="progress-bar">
                  <div class="progress-fill" style="width:""" + passRate + """
            %">""" + passRate + """
            %</div>
                </div>
              </div>

              <!-- Info -->
              <div class="info-grid">
                <div class="info-box">
                  <h3>📥 Input Format</h3>
                  <p>""" + esc(problem.inputFormat) + """
            </p>
                </div>
                <div class="info-box">
                  <h3>📤 Output Format</h3>
                  <p>""" + esc(problem.outputFormat) + """
            </p>
                </div>
              </div>

              <!-- Table -->
              <div class="table-wrap">
                <h2>🧪 Chi tiết testcase</h2>
                <table>
                  <thead>
                    <tr>
                      <th>#</th><th>Verdict</th><th>Loại</th>
                      <th>Input</th><th>Expected</th><th>Actual</th><th>Time</th>
                    </tr>
                  </thead>
                  <tbody>
            """ + rows + """
                  </tbody>
                </table>
              </div>

              <!-- Code -->
              <div class="code-section">
                <h2>💻 Code mẫu</h2>
                <div class="code-tabs">
                  <button class="code-tab ac">✅ AC Code</button>
                  <button class="code-tab wa">❌ WA Code</button>
                  <button class="code-tab tle">⏱ TLE Code</button>
                </div>
                <div class="code-block">
                  <div id="ac-code">
                    <pre>""" + esc(problem.acCode) + """
            </pre>
                  </div>
                </div>
              </div>

              <div class="footer">Được tạo bởi Testcase Generator — IOI/ICPC Tool · """ + now + """
            </div>
            </div>
            </body>
            </html>
            """;
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}