package com.testcasegen.gui;

import com.testcasegen.ai.ProblemAnalyzer;
import com.testcasegen.config.AppConfig;
import com.testcasegen.executor.CodeExecutor;
import com.testcasegen.model.Problem;
import com.testcasegen.model.TestCase;
import com.testcasegen.report.ReportGenerator;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.io.File;
import java.util.List;

public class MainWindow {

    // ── Bảng màu (Light theme) ────────────────────────────────────
    private static final Color C_AC      = new Color(0x16A34A);
    private static final Color C_AC_BG   = new Color(0xDCFCE7);
    private static final Color C_WA      = new Color(0xDC2626);
    private static final Color C_WA_BG   = new Color(0xFEE2E2);
    private static final Color C_TLE     = new Color(0xD97706);
    private static final Color C_TLE_BG  = new Color(0xFEF3C7);
    private static final Color C_CE      = new Color(0x7C3AED);
    private static final Color C_CE_BG   = new Color(0xEDE9FE);
    private static final Color C_RE      = new Color(0xBE185D);

    // Nền
    private static final Color C_BG      = new Color(0xF1F5F9);
    private static final Color C_SURFACE = Color.WHITE;
    private static final Color C_BORDER  = new Color(0xE2E8F0);
    private static final Color C_BORDER2 = new Color(0xCBD5E1);

    // Text
    private static final Color C_TEXT    = new Color(0x1E293B);
    private static final Color C_SUBTEXT = new Color(0x64748B);
    private static final Color C_HEADER  = new Color(0x0F172A);

    // Table
    private static final Color C_TH_BG   = new Color(0xF8FAFC);
    private static final Color C_ROW_ODD = Color.WHITE;
    private static final Color C_ROW_EVN = new Color(0xF8FAFC);
    private static final Color C_ROW_SEL = new Color(0xDBEAFE);

    // Buttons
    private static final Color C_BTN_PRIMARY = new Color(0x2563EB);
    private static final Color C_BTN_SUCCESS = new Color(0x16A34A);
    private static final Color C_BTN_ORANGE  = new Color(0xEA580C);
    private static final Color C_BTN_PURPLE  = new Color(0x7C3AED);

    // Fonts
    private static final Font F_TITLE   = new Font("Segoe UI", Font.BOLD,  15);
    private static final Font F_BODY    = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font F_MONO    = new Font("Consolas",  Font.PLAIN, 12);
    private static final Font F_BOLD    = new Font("Segoe UI", Font.BOLD,  13);
    private static final Font F_SMALL   = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font F_LABEL   = new Font("Segoe UI", Font.BOLD,  11);
    private static final Font F_TH      = new Font("Segoe UI", Font.BOLD,  12);
    private static final Font F_VERDICT = new Font("Segoe UI", Font.BOLD,  13);

    // ── State ────────────────────────────────────────────────────
    private Problem currentProblem = new Problem();
    private File    selectedImage  = null;

    // ── Components ───────────────────────────────────────────────
    private JFrame      frame;
    private JTabbedPane tabs;

    private JTextArea problemInput;
    private JLabel    imageName;
    private JTextArea aiLog;
    private JButton   btnUpload, btnAnalyze;

    private DefaultTableModel tableModel;
    private JTable            table;
    private JButton           btnRunAll;
    private JProgressBar      progressBar;
    private JLabel            lblStatus;
    private JComboBox<String> codeSelector;

    private JLabel lblSummary;
    private JPanel cardsPanel;

    private JButton btnExport;
    private JLabel  lblReportPath;

    private JPasswordField fieldApiKey;
    private JTextField     fieldModel;
    private JTextField     fieldTimeout;
    private JLabel         lblConfigPath;
    private JLabel         lblApiStatus;

    // ─────────────────────────────────────────────────────────────

    public MainWindow() {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) {}
        buildUI();
    }

    // ════════════════════════════════════════════════════════════
    //  BUILD UI
    // ════════════════════════════════════════════════════════════
    private void buildUI() {
        frame = new JFrame("Testcase Generator — IOI / ICPC");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1060, 720);
        frame.setMinimumSize(new Dimension(840, 580));
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(C_BG);

        tabs = new JTabbedPane(JTabbedPane.TOP);
        tabs.setFont(F_BOLD);
        tabs.setBackground(C_BG);

        tabs.addTab("  📝  Nhập đề  ",   tab1());
        tabs.addTab("  🧪  Testcase  ",  tab2());
        tabs.addTab("  📊  Kết quả  ",   tab3());
        tabs.addTab("  📄  Báo cáo  ",   tab4());
        tabs.addTab("  ⚙  Cài đặt  ",   tab5());

        frame.add(tabs);

        if (!AppConfig.getInstance().hasApiKey()) {
            SwingUtilities.invokeLater(() -> {
                tabs.setSelectedIndex(4);
                JOptionPane.showMessageDialog(frame,
                    "Chưa có API key!\n\nVui lòng nhập Groq API key trong tab [⚙ Cài đặt].\n" +
                    "Đăng ký miễn phí tại: https://console.groq.com",
                    "Cần cấu hình", JOptionPane.WARNING_MESSAGE);
            });
        }
    }

    // ════════════════════════════════════════════════════════════
    //  TAB 1 — NHẬP ĐỀ
    // ════════════════════════════════════════════════════════════
    private JPanel tab1() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(C_BG);
        root.setBorder(pad(16));

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setBackground(C_BG);
        titleRow.add(lbl("Dán nội dung đề bài vào ô dưới:", F_TITLE, C_HEADER), BorderLayout.WEST);
        titleRow.add(lbl("Hỗ trợ text và ảnh đề bài", F_SMALL, C_SUBTEXT), BorderLayout.EAST);
        root.add(titleRow, BorderLayout.NORTH);

        problemInput = new JTextArea();
        problemInput.setFont(F_MONO);
        problemInput.setLineWrap(true);
        problemInput.setWrapStyleWord(true);
        problemInput.setBackground(C_SURFACE);
        problemInput.setForeground(C_TEXT);
        problemInput.setCaretColor(C_BTN_PRIMARY);
        problemInput.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        problemInput.setText(
            "Nhập đề bài tại đây...\n\nVí dụ:\n" +
            "Cho hai số nguyên a và b. Tính tổng a + b.\n" +
            "Input: 1 dòng chứa a và b (1 <= a,b <= 10^9)\n" +
            "Output: in ra tổng a + b\nTime limit: 1s"
        );
        JScrollPane sc = new JScrollPane(problemInput);
        sc.setBorder(BorderFactory.createLineBorder(C_BORDER2, 1));
        root.add(sc, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setBackground(C_BG);

        JPanel uploadRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        uploadRow.setBackground(C_BG);
        btnUpload = mkOutlineBtn("🖼  Upload ảnh đề", C_BTN_PRIMARY);
        imageName = lbl("Chưa chọn ảnh", F_SMALL, C_SUBTEXT);
        uploadRow.add(btnUpload);
        uploadRow.add(imageName);

        aiLog = new JTextArea(5, 0);
        aiLog.setEditable(false);
        aiLog.setFont(F_MONO);
        aiLog.setForeground(new Color(0x15803D));
        aiLog.setBackground(new Color(0xF0FDF4));
        aiLog.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane logSc = new JScrollPane(aiLog);
        logSc.getViewport().setBackground(new Color(0xF0FDF4));
        TitledBorder logBorder = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(0xBBF7D0), 1), "  AI Log  ");
        logBorder.setTitleFont(F_LABEL);
        logBorder.setTitleColor(C_SUBTEXT);
        logSc.setBorder(logBorder);

        btnAnalyze = mkSolidBtn("▶  Phân tích đề & Sinh testcase", C_BTN_SUCCESS);
        btnAnalyze.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnAnalyze.setPreferredSize(new Dimension(320, 46));
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        btnRow.setBackground(C_BG);
        btnRow.add(btnAnalyze);

        bottom.add(uploadRow, BorderLayout.NORTH);
        bottom.add(logSc,     BorderLayout.CENTER);
        bottom.add(btnRow,    BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);

        btnUpload.addActionListener(e -> onUpload());
        btnAnalyze.addActionListener(e -> onAnalyze());
        return root;
    }

    // ════════════════════════════════════════════════════════════
    //  TAB 2 — TESTCASE
    // ════════════════════════════════════════════════════════════
    private JPanel tab2() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(C_BG);
        root.setBorder(pad(16));

        // Cột đầy đủ, tên tiếng Việt rõ ràng
        String[] cols = {
            "#",
            "Loại TC",
            "Mô tả",
            "Input",
            "Expected Output",
            "Verdict",
            "Time (ms)"
        };

        tableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };

        table = new JTable(tableModel);
        table.setFont(F_MONO);
        table.setRowHeight(34);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(C_BORDER);
        table.setBackground(C_SURFACE);
        table.setForeground(C_TEXT);
        table.setSelectionBackground(C_ROW_SEL);
        table.setSelectionForeground(C_TEXT);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new Dimension(0, 0));

        // ── Header renderer đẹp ──
        JTableHeader header = table.getTableHeader();
        header.setFont(F_TH);
        header.setBackground(C_TH_BG);
        header.setForeground(C_SUBTEXT);
        header.setPreferredSize(new Dimension(header.getWidth(), 40));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer hdrR = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                l.setBackground(C_TH_BG);
                l.setForeground(C_SUBTEXT);
                l.setFont(F_TH);
                l.setOpaque(true);
                l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 2, 1, C_BORDER),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)
                ));
                l.setHorizontalAlignment((c == 0 || c == 5 || c == 6) ? CENTER : LEFT);
                return l;
            }
        };
        for (int i = 0; i < cols.length; i++)
            header.getColumnModel().getColumn(i).setHeaderRenderer(hdrR);

        // ── Cell renderer zebra ──
        DefaultTableCellRenderer cellR = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                if (!sel) {
                    l.setBackground(r % 2 == 0 ? C_ROW_ODD : C_ROW_EVN);
                    l.setForeground(C_TEXT);
                }
                l.setFont(c == 0 ? F_BOLD : F_MONO);
                l.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                l.setHorizontalAlignment((c == 0 || c == 6) ? CENTER : LEFT);
                return l;
            }
        };
        for (int i = 0; i < cols.length; i++) {
            if (i != 5) table.getColumnModel().getColumn(i).setCellRenderer(cellR);
        }
        table.getColumnModel().getColumn(5).setCellRenderer(new VerdictRenderer());

        int[] ws = {38, 78, 200, 175, 175, 84, 80};
        for (int i = 0; i < ws.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(ws[i]);

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(C_BORDER2, 1));
        sp.getViewport().setBackground(C_SURFACE);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        root.add(sp, BorderLayout.CENTER);

        // ── Bottom bar ──
        JPanel bottomBar = new JPanel(new BorderLayout(10, 0));
        bottomBar.setBackground(C_SURFACE);
        bottomBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, C_BORDER2),
            BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setString("Chưa chạy");
        progressBar.setFont(F_SMALL);
        progressBar.setForeground(C_BTN_PRIMARY);
        progressBar.setBackground(new Color(0xE2E8F0));
        progressBar.setBorderPainted(false);
        progressBar.setPreferredSize(new Dimension(0, 8));

        lblStatus = lbl("Nhấn 'Chạy tất cả' để bắt đầu.", F_SMALL, C_SUBTEXT);
        lblStatus.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));

        JPanel leftBar = new JPanel(new BorderLayout(4, 0));
        leftBar.setBackground(C_SURFACE);
        leftBar.add(progressBar, BorderLayout.CENTER);
        leftBar.add(lblStatus,   BorderLayout.SOUTH);

        codeSelector = new JComboBox<>(new String[]{
            "  AC  — Code đúng",
            "  WA  — Code sai",
            "  TLE — Code chậm"
        });
        codeSelector.setFont(F_BODY);
        codeSelector.setPreferredSize(new Dimension(190, 40));
        codeSelector.setToolTipText("Chọn loại code để chạy");

        btnRunAll = mkSolidBtn("▶  Chạy tất cả", C_BTN_ORANGE);
        btnRunAll.setFont(F_BOLD);
        btnRunAll.setPreferredSize(new Dimension(160, 40));

        JPanel rightBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBar.setBackground(C_SURFACE);
        rightBar.add(lbl("Code:", F_LABEL, C_SUBTEXT));
        rightBar.add(codeSelector);
        rightBar.add(btnRunAll);

        bottomBar.add(leftBar,  BorderLayout.CENTER);
        bottomBar.add(rightBar, BorderLayout.EAST);
        root.add(bottomBar, BorderLayout.SOUTH);

        btnRunAll.addActionListener(e -> onRunAll());
        return root;
    }

    // ════════════════════════════════════════════════════════════
    //  TAB 3 — KẾT QUẢ
    // ════════════════════════════════════════════════════════════
    private JPanel tab3() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(C_BG);
        root.setBorder(pad(16));

        JPanel summaryBar = new JPanel(new BorderLayout());
        summaryBar.setBackground(C_SURFACE);
        summaryBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(C_BORDER2, 1),
            BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));
        lblSummary = lbl("Chưa có kết quả. Hãy chạy testcase ở tab Testcase trước.", F_BOLD, C_HEADER);
        summaryBar.add(lblSummary, BorderLayout.WEST);
        root.add(summaryBar, BorderLayout.NORTH);

        cardsPanel = new JPanel();
        cardsPanel.setLayout(new BoxLayout(cardsPanel, BoxLayout.Y_AXIS));
        cardsPanel.setBackground(C_BG);
        cardsPanel.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));

        JScrollPane sp = new JScrollPane(cardsPanel);
        sp.setBorder(null);
        sp.getViewport().setBackground(C_BG);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        root.add(sp, BorderLayout.CENTER);
        return root;
    }

    // ════════════════════════════════════════════════════════════
    //  TAB 4 — BÁO CÁO
    // ════════════════════════════════════════════════════════════
    private JPanel tab4() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(C_BG);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(12, 12, 12, 12);

        JPanel card = card();
        card.setLayout(new BorderLayout(16, 16));

        JPanel infoPanel = new JPanel(new BorderLayout(4, 6));
        infoPanel.setBackground(C_SURFACE);
        infoPanel.add(lbl("Xuất báo cáo HTML", F_TITLE, C_HEADER), BorderLayout.NORTH);
        infoPanel.add(lbl("Tổng hợp kết quả tất cả testcase thành file HTML, mở bằng trình duyệt.", F_BODY, C_SUBTEXT), BorderLayout.CENTER);
        card.add(infoPanel, BorderLayout.NORTH);

        btnExport = mkSolidBtn("📥  Xuất báo cáo HTML", C_BTN_PURPLE);
        btnExport.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnExport.setPreferredSize(new Dimension(230, 46));
        lblReportPath = lbl("Chưa xuất.", F_SMALL, C_SUBTEXT);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        row.setBackground(C_SURFACE);
        row.add(btnExport);
        row.add(lblReportPath);
        card.add(row, BorderLayout.CENTER);

        g.gridx = 0; g.gridy = 0; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
        root.add(card, g);

        btnExport.addActionListener(e -> onExport());
        return root;
    }

    // ════════════════════════════════════════════════════════════
    //  TAB 5 — CÀI ĐẶT
    // ════════════════════════════════════════════════════════════
    private JPanel tab5() {
        AppConfig cfg = AppConfig.getInstance();

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(C_BG);
        root.setBorder(pad(16));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill   = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;

        JPanel card = card();
        card.setLayout(new GridBagLayout());
        GridBagConstraints cg = new GridBagConstraints();
        cg.insets  = new Insets(8, 4, 8, 4);
        cg.anchor  = GridBagConstraints.WEST;
        cg.fill    = GridBagConstraints.HORIZONTAL;

        int row = 0;

        cg.gridx = 0; cg.gridy = row; cg.gridwidth = 2; cg.weightx = 1;
        card.add(lbl("Cấu hình API & Hệ thống", F_TITLE, C_HEADER), cg);
        cg.gridwidth = 1; row++;

        JSeparator sep = new JSeparator(); sep.setForeground(C_BORDER);
        cg.gridx = 0; cg.gridy = row; cg.gridwidth = 2;
        card.add(sep, cg); cg.gridwidth = 1; row++;

        cg.gridx = 0; cg.gridy = row; cg.weightx = 0;
        card.add(lbl("Groq API Key  *", F_BOLD, C_TEXT), cg);
        fieldApiKey = new JPasswordField(cfg.getApiKey(), 38);
        fieldApiKey.setFont(F_MONO);
        fieldApiKey.setEchoChar('●');
        fieldApiKey.setBorder(inputBorder());
        cg.gridx = 1; cg.weightx = 1;
        card.add(fieldApiKey, cg); row++;

        JCheckBox chkShow = new JCheckBox("Hiển thị key");
        chkShow.setBackground(C_SURFACE);
        chkShow.setFont(F_BODY);
        chkShow.setForeground(C_SUBTEXT);
        chkShow.addActionListener(e ->
            fieldApiKey.setEchoChar(chkShow.isSelected() ? (char) 0 : '●'));
        cg.gridx = 1; cg.gridy = row++;
        card.add(chkShow, cg);

        JLabel linkGroq = lbl(
            "<html><a href=''>Lấy API key miễn phí tại: console.groq.com</a></html>",
            F_BODY, C_BTN_PRIMARY);
        linkGroq.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        linkGroq.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                try { Desktop.getDesktop().browse(java.net.URI.create("https://console.groq.com")); }
                catch (Exception ex) { log("Không mở được trình duyệt."); }
            }
        });
        cg.gridx = 1; cg.gridy = row++;
        card.add(linkGroq, cg);

        cg.gridx = 0; cg.gridy = row; cg.weightx = 0;
        card.add(lbl("Model AI", F_BOLD, C_TEXT), cg);
        String[] models = {
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "meta-llama/llama-4-scout-17b-16e-instruct"
        };
        JComboBox<String> comboModel = new JComboBox<>(models);
        comboModel.setFont(F_BODY);
        comboModel.setSelectedItem(cfg.getModel());
        comboModel.setEditable(true);
        fieldModel = new JTextField(cfg.getModel());
        fieldModel.setVisible(false);
        comboModel.addActionListener(e ->
            fieldModel.setText((String) comboModel.getSelectedItem()));
        fieldModel.setText(cfg.getModel());
        cg.gridx = 1; cg.weightx = 1;
        card.add(comboModel, cg); row++;

        cg.gridx = 0; cg.gridy = row; cg.weightx = 0;
        card.add(lbl("Timeout chạy code (giây)", F_BOLD, C_TEXT), cg);
        fieldTimeout = new JTextField(String.valueOf(cfg.getExecutorTimeout()), 8);
        fieldTimeout.setFont(F_BODY);
        fieldTimeout.setBorder(inputBorder());
        cg.gridx = 1; cg.weightx = 1;
        card.add(fieldTimeout, cg); row++;

        boolean hasKey = cfg.hasApiKey();
        lblApiStatus = lbl(
            hasKey ? "✓  API key đã được cấu hình" : "✗  Chưa có API key",
            F_BOLD, hasKey ? C_AC : C_WA);
        cg.gridx = 0; cg.gridy = row; cg.gridwidth = 2;
        card.add(lblApiStatus, cg); cg.gridwidth = 1; row++;

        lblConfigPath = lbl("File: " + cfg.getConfigFilePath(), new Font("Consolas", Font.PLAIN, 11), C_SUBTEXT);
        cg.gridx = 0; cg.gridy = row; cg.gridwidth = 2;
        card.add(lblConfigPath, cg); cg.gridwidth = 1; row++;

        JButton btnSave = mkSolidBtn("💾  Lưu cấu hình", C_BTN_SUCCESS);
        btnSave.setFont(F_BOLD);
        btnSave.setPreferredSize(new Dimension(180, 40));
        btnSave.addActionListener(e -> onSaveSettings(
            new String(fieldApiKey.getPassword()),
            fieldModel.getText().trim(),
            fieldTimeout.getText().trim()
        ));

        JButton btnTest = mkOutlineBtn("🔗  Kiểm tra kết nối", C_BTN_PRIMARY);
        btnTest.setFont(F_BOLD);
        btnTest.setPreferredSize(new Dimension(200, 40));
        btnTest.addActionListener(e -> onTestConnection());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnRow.setBackground(C_SURFACE);
        btnRow.add(btnSave);
        btnRow.add(btnTest);
        cg.gridx = 0; cg.gridy = row; cg.gridwidth = 2;
        card.add(btnRow, cg);

        comboModel.addActionListener(e -> {
            Object sel = comboModel.getSelectedItem();
            if (sel != null) fieldModel.setText(sel.toString().trim());
        });

        g.gridx = 0; g.gridy = 0;
        root.add(card, g);
        g.gridy = 1; g.weighty = 1;
        root.add(Box.createVerticalGlue(), g);
        return root;
    }

    // ════════════════════════════════════════════════════════════
    //  EVENT HANDLERS (logic không đổi)
    // ════════════════════════════════════════════════════════════

    private void onSaveSettings(String apiKey, String model, String timeoutStr) {
        if (apiKey.isBlank()) {
            JOptionPane.showMessageDialog(frame, "API key không được để trống!", "Lỗi", JOptionPane.ERROR_MESSAGE); return;
        }
        if (model.isBlank()) {
            JOptionPane.showMessageDialog(frame, "Tên model không được để trống!", "Lỗi", JOptionPane.ERROR_MESSAGE); return;
        }
        int timeout;
        try {
            timeout = Integer.parseInt(timeoutStr);
            if (timeout < 1 || timeout > 60) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(frame, "Timeout phải là số nguyên từ 1 đến 60!", "Lỗi", JOptionPane.ERROR_MESSAGE); return;
        }
        AppConfig cfg = AppConfig.getInstance();
        cfg.setApiKey(apiKey);
        cfg.setModel(model);
        cfg.set(AppConfig.KEY_EXEC_TIMEOUT, String.valueOf(timeout));
        lblApiStatus.setText("✓  API key đã được lưu");
        lblApiStatus.setForeground(C_AC);
        lblConfigPath.setText("File: " + cfg.getConfigFilePath());
        JOptionPane.showMessageDialog(frame, "Đã lưu cấu hình!\nFile: " + cfg.getConfigFilePath(), "Lưu thành công", JOptionPane.INFORMATION_MESSAGE);
    }

    private void onTestConnection() {
        if (!AppConfig.getInstance().hasApiKey()) {
            JOptionPane.showMessageDialog(frame, "Chưa có API key. Hãy nhập và lưu trước!", "Chưa có key", JOptionPane.WARNING_MESSAGE); return;
        }
        lblApiStatus.setText("⏳  Đang kiểm tra...");
        lblApiStatus.setForeground(C_TLE);
        new SwingWorker<String, Void>() {
            protected String doInBackground() throws Exception {
                com.testcasegen.ai.GeminiClient client = new com.testcasegen.ai.GeminiClient();
                return client.askText("Trả lời đúng 1 từ: OK");
            }
            protected void done() {
                try {
                    String result = get();
                    lblApiStatus.setText("✓  Kết nối thành công! Phản hồi: " + result.trim());
                    lblApiStatus.setForeground(C_AC);
                    JOptionPane.showMessageDialog(frame, "Kết nối Groq API thành công!\nModel: " + AppConfig.getInstance().getModel(), "Thành công", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    lblApiStatus.setText("✗  Lỗi: " + ex.getMessage());
                    lblApiStatus.setForeground(C_WA);
                    JOptionPane.showMessageDialog(frame, "Lỗi kết nối:\n" + ex.getMessage(), "Thất bại", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void onUpload() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Chọn ảnh đề bài");
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Ảnh (PNG, JPG, BMP)", "png", "jpg", "jpeg", "bmp"));
        if (fc.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            selectedImage = fc.getSelectedFile();
            imageName.setText("✓  " + selectedImage.getName());
            imageName.setForeground(C_AC);
            log("Đã chọn: " + selectedImage.getName() + String.format(" (%.1f KB)", selectedImage.length() / 1024.0));
        }
    }

    private void onAnalyze() {
        String text  = problemInput.getText().trim();
        boolean hasT = !text.isEmpty() && !text.startsWith("Nhập đề bài");
        boolean hasI = selectedImage != null;
        if (!hasT && !hasI) {
            JOptionPane.showMessageDialog(frame, "Vui lòng nhập nội dung đề bài hoặc upload ảnh đề!", "Thiếu dữ liệu", JOptionPane.WARNING_MESSAGE); return;
        }
        btnAnalyze.setEnabled(false);
        aiLog.setText("");
        final String finalText  = hasT ? text : null;
        final File   finalImage = hasI ? selectedImage : null;
        new SwingWorker<Void, String>() {
            protected Void doInBackground() throws Exception {
                ProblemAnalyzer a = new ProblemAnalyzer();
                if (finalImage != null) {
                    publish("[1/3] OCR ảnh...");
                    currentProblem = a.analyzeFromImage(finalImage);
                    if (currentProblem.ocrText != null)
                        SwingUtilities.invokeLater(() -> problemInput.setText(currentProblem.ocrText));
                } else {
                    publish("[1/3] Phân tích đề bài...");
                    currentProblem = a.analyzeFromText(finalText);
                }
                publish("[2/3] Sinh testcase...");
                a.generateTestCases(currentProblem);
                publish("[3/3] Sinh code AC / WA / TLE...");
                a.generateSampleCodes(currentProblem);
                return null;
            }
            protected void process(List<String> c) { c.forEach(m -> log(m)); }
            protected void done() {
                btnAnalyze.setEnabled(true);
                try {
                    get();
                    log("✓ HOÀN TẤT! " + currentProblem.testCases.size() + " testcase.");
                    reloadTable();
                    tabs.setSelectedIndex(1);
                } catch (Exception ex) {
                    log("✗ LỖI: " + ex.getMessage());
                    JOptionPane.showMessageDialog(frame, ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void onRunAll() {
        if (currentProblem.testCases == null || currentProblem.testCases.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Chưa có testcase. Hãy phân tích đề trước!", "Thiếu dữ liệu", JOptionPane.WARNING_MESSAGE); return;
        }
        int sel = codeSelector.getSelectedIndex();
        String selectedCode = switch (sel) {
            case 1  -> currentProblem.waCode;
            case 2  -> currentProblem.tleCode;
            default -> currentProblem.acCode;
        };
        String selectedLabel = switch (sel) {
            case 1 -> "WA"; case 2 -> "TLE"; default -> "AC";
        };
        if (selectedCode == null || selectedCode.isBlank()) {
            JOptionPane.showMessageDialog(frame, "Chưa có code " + selectedLabel + ". Hãy phân tích đề trước!", "Thiếu dữ liệu", JOptionPane.WARNING_MESSAGE); return;
        }
        btnRunAll.setEnabled(false);
        progressBar.setValue(0);
        lblStatus.setText("Đang chạy với code " + selectedLabel + "...");
        int total = currentProblem.testCases.size();
        int tl    = currentProblem.timeLimitSeconds > 0 ? currentProblem.timeLimitSeconds : 2;
        new SwingWorker<Void, Integer>() {
            protected Void doInBackground() {
                CodeExecutor ex = new CodeExecutor();
                for (int i = 0; i < currentProblem.testCases.size(); i++) {
                    TestCase tc = currentProblem.testCases.get(i);
                    ex.execute(selectedCode, tc.input, tl, tc);
                    publish(i + 1);
                }
                return null;
            }
            protected void process(List<Integer> c) {
                int done = c.get(c.size() - 1);
                progressBar.setValue((int)(done * 100.0 / total));
                progressBar.setString(done + " / " + total);
                lblStatus.setText("[" + selectedLabel + "] Đang chạy testcase " + done + "...");
                reloadTable();
            }
            protected void done() {
                btnRunAll.setEnabled(true);
                lblStatus.setText("✓ [" + selectedLabel + "] HOÀN THÀNH " + total + " testcase!");
                progressBar.setString("Xong — " + total + "/" + total);
                reloadTable();
                reloadResultTab();
                tabs.setSelectedIndex(2);
            }
        }.execute();
    }

    private void onExport() {
        if (currentProblem.testCases == null || currentProblem.testCases.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Không có dữ liệu để xuất!", "Lỗi", JOptionPane.WARNING_MESSAGE); return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Lưu báo cáo HTML");
        String name = currentProblem.title != null ? currentProblem.title.replaceAll("[^a-zA-Z0-9]", "_") : "bao_cao";
        fc.setSelectedFile(new File("report_" + name + ".html"));
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("HTML", "html"));
        if (fc.showSaveDialog(frame) == JFileChooser.APPROVE_OPTION) {
            File dest = fc.getSelectedFile();
            if (!dest.getName().endsWith(".html"))
                dest = new File(dest.getParent(), dest.getName() + ".html");
            try {
                new ReportGenerator().generate(currentProblem, dest.getAbsolutePath());
                lblReportPath.setText(dest.getAbsolutePath());
                lblReportPath.setForeground(C_AC);
                JOptionPane.showMessageDialog(frame, "Đã xuất báo cáo:\n" + dest.getAbsolutePath());
            } catch (Exception e) {
                JOptionPane.showMessageDialog(frame, "Lỗi xuất:\n" + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ════════════════════════════════════════════════════════════
    //  CẬP NHẬT UI
    // ════════════════════════════════════════════════════════════
    private void log(String msg) {
        SwingUtilities.invokeLater(() -> aiLog.append(msg + "\n"));
    }

    private void reloadTable() {
        tableModel.setRowCount(0);
        if (currentProblem.testCases == null) return;
        for (int i = 0; i < currentProblem.testCases.size(); i++) {
            TestCase tc = currentProblem.testCases.get(i);
            tableModel.addRow(new Object[]{
                i + 1,
                tc.type        != null ? tc.type        : "",
                tc.description != null ? tc.description : "",
                preview(tc.input),
                preview(tc.expectedOutput),
                tc.verdict     != null ? tc.verdict     : "—",
                tc.runtimeMs   >  0    ? tc.runtimeMs   : "—"
            });
        }
    }

    private void reloadResultTab() {
        cardsPanel.removeAll();
        if (currentProblem.testCases == null) return;
        long ac = cnt("AC"), wa = cnt("WA"), tle = cnt("TLE"), ce = cnt("CE");
        int  tot = currentProblem.testCases.size();
        int  pct = tot > 0 ? (int)(ac * 100 / tot) : 0;
        lblSummary.setText(String.format(
            "Tổng: %d  ·  ✓ AC: %d  ·  ✗ WA: %d  ·  ⏱ TLE: %d  ·  ⚠ CE: %d  ·  Tỉ lệ: %d%%",
            tot, ac, wa, tle, ce, pct));
        lblSummary.setForeground(pct == 100 ? C_AC : pct >= 50 ? C_TLE : C_WA);
        for (int i = 0; i < currentProblem.testCases.size(); i++) {
            cardsPanel.add(buildCard(i + 1, currentProblem.testCases.get(i)));
            cardsPanel.add(Box.createVerticalStrut(6));
        }
        cardsPanel.revalidate();
        cardsPanel.repaint();
    }

    private long cnt(String v) {
        return currentProblem.testCases.stream().filter(t -> v.equals(t.verdict)).count();
    }

    // ════════════════════════════════════════════════════════════
    //  CARD KẾT QUẢ
    // ════════════════════════════════════════════════════════════
    private JPanel buildCard(int idx, TestCase tc) {
        Color vc  = verdictColor(tc.verdict);
        Color vcB = verdictBg(tc.verdict);

        JPanel card = new JPanel(new BorderLayout(8, 4));
        card.setBackground(C_SURFACE);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 118));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 4, 0, 0, vc),
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(C_BORDER, 1),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
            )
        ));

        // Verdict pill
        JLabel lVerdict = new JLabel(tc.verdict != null ? tc.verdict : "—") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(vcB);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lVerdict.setFont(F_VERDICT);
        lVerdict.setForeground(vc);
        lVerdict.setOpaque(false);
        lVerdict.setHorizontalAlignment(SwingConstants.CENTER);
        lVerdict.setBorder(BorderFactory.createEmptyBorder(5, 14, 5, 14));
        lVerdict.setPreferredSize(new Dimension(76, 34));

        String hdr = String.format("#%d  [%s]  %s  ·  %dms",
            idx,
            tc.type        != null ? tc.type        : "?",
            tc.description != null ? tc.description : "",
            tc.runtimeMs);
        JLabel lHdr = lbl(hdr, F_BOLD, C_HEADER);

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setBackground(C_SURFACE);
        top.add(lHdr,     BorderLayout.CENTER);
        top.add(lVerdict, BorderLayout.EAST);

        JPanel body = new JPanel(new GridLayout(2, 1, 2, 2));
        body.setBackground(C_SURFACE);
        body.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        body.add(lbl("Expected : " + preview(tc.expectedOutput), F_MONO, C_SUBTEXT));

        if ("CE".equals(tc.verdict)) {
            JLabel lCE = lbl("CE       : " + preview(tc.actualOutput), F_MONO, C_CE);
            lCE.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lCE.setToolTipText("Click để xem lỗi biên dịch đầy đủ");
            final int ci = idx;
            lCE.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    JTextArea ta = new JTextArea(tc.actualOutput != null ? tc.actualOutput : "(no error)", 18, 60);
                    ta.setFont(F_MONO); ta.setEditable(false);
                    JOptionPane.showMessageDialog(frame, new JScrollPane(ta), "Lỗi biên dịch #" + ci, JOptionPane.ERROR_MESSAGE);
                }
            });
            body.add(lCE);
        } else {
            body.add(lbl("Actual   : " + preview(tc.actualOutput), F_MONO,
                "AC".equals(tc.verdict) ? C_AC : C_WA));
        }

        card.add(top,  BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    // ════════════════════════════════════════════════════════════
    //  TIỆN ÍCH
    // ════════════════════════════════════════════════════════════
    private static String preview(String s) {
        if (s == null) return "(null)";
        String f = s.replace("\r\n", " ").replace("\n", " | ").replace("\r", "");
        return f.length() > 48 ? f.substring(0, 48) + "…" : f;
    }

    private static Color verdictColor(String v) {
        if (v == null) return new Color(0x94A3B8);
        return switch (v) {
            case "AC"  -> C_AC;
            case "WA"  -> C_WA;
            case "TLE" -> C_TLE;
            case "CE"  -> C_CE;
            case "RE"  -> C_RE;
            default    -> new Color(0x94A3B8);
        };
    }

    private static Color verdictBg(String v) {
        if (v == null) return new Color(0xF1F5F9);
        return switch (v) {
            case "AC"  -> C_AC_BG;
            case "WA"  -> C_WA_BG;
            case "TLE" -> C_TLE_BG;
            case "CE"  -> C_CE_BG;
            default    -> new Color(0xF1F5F9);
        };
    }

    private static JLabel lbl(String t, Font f, Color c) {
        JLabel l = new JLabel(t); l.setFont(f); l.setForeground(c); return l;
    }

    /** Nút solid — màu nền đặc, chữ trắng, hover tối hơn */
    private static JButton mkSolidBtn(String text, Color bg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFont(F_BOLD);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(bg.darker()); }
            public void mouseExited(java.awt.event.MouseEvent e)  { b.setBackground(bg); }
        });
        return b;
    }

    /** Nút outline — viền màu accent, nền trắng */
    private static JButton mkOutlineBtn(String text, Color accent) {
        JButton b = new JButton(text);
        b.setBackground(C_SURFACE);
        b.setForeground(accent);
        b.setFont(F_BOLD);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(accent, 1),
            BorderFactory.createEmptyBorder(9, 18, 9, 18)
        ));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                b.setBackground(new Color(
                    accent.getRed(), accent.getGreen(), accent.getBlue(), 15));
            }
            public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(C_SURFACE); }
        });
        return b;
    }

    /** Card trắng với border nhẹ */
    private static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(C_SURFACE);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(C_BORDER2, 1),
            BorderFactory.createEmptyBorder(20, 24, 24, 24)
        ));
        return p;
    }

    private static Border inputBorder() {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(C_BORDER2, 1),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        );
    }

    private static Border pad(int p) {
        return BorderFactory.createEmptyBorder(p, p, p, p);
    }

    // ── Verdict renderer ─────────────────────────────────────────
    private static class VerdictRenderer extends DefaultTableCellRenderer {
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean sel, boolean foc, int r, int c) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, foc, r, c);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            String vs = v != null ? v.toString() : "";
            l.setFont(new Font("Segoe UI", Font.BOLD, 12));
            if (!sel) l.setBackground(r % 2 == 0 ? C_ROW_ODD : C_ROW_EVN);
            l.setForeground(verdictColor(vs));
            l.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            return l;
        }
    }

    // ════════════════════════════════════════════════════════════
    //  ENTRY POINT
    // ════════════════════════════════════════════════════════════
    public void show() {
        SwingUtilities.invokeLater(() -> frame.setVisible(true));
    }

    public static void main(String[] args) {
        new MainWindow().show();
    }
}