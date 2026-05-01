package proofvault.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;

import proofvault.model.CaseRecord;
import proofvault.model.EvidenceRecord;
import proofvault.model.User;
import proofvault.model.VerificationLog;
import proofvault.service.ProofVaultService;

public class DashboardFrame extends JFrame {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ProofVaultService service;
    private final User user;
    private final JFrame loginFrame;
    private final DefaultListModel<CaseRecord> caseListModel = new DefaultListModel<>();
    private final JList<CaseRecord> caseList = new JList<>(caseListModel);
    private final DefaultTableModel evidenceTableModel = new DefaultTableModel(
            new Object[] { "File", "SHA-256", "Uploaded At", "Size (bytes)" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable evidenceTable = new JTable(evidenceTableModel);
    private final DefaultTableModel logTableModel = new DefaultTableModel(
            new Object[] { "Checked File", "Result", "Verified At", "Observed Hash" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable logTable = new JTable(logTableModel);
    private final JTextArea caseDetailsArea = new JTextArea();

    public DashboardFrame(ProofVaultService service, User user, JFrame loginFrame) {
        this.service = service;
        this.user = user;
        this.loginFrame = loginFrame;

        setTitle("ProofVault Dashboard");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(new Dimension(1200, 720));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);

        caseList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        caseList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                refreshCaseDetails();
            }
        });

        evidenceTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                refreshLogs();
            }
        });

        refreshCases();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        header.add(new JLabel("Signed in as " + user.getName() + " (" + user.getEmail() + ")"), BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton newCaseButton = new JButton("New Case");
        newCaseButton.addActionListener(event -> createCase());
        JButton addEvidenceButton = new JButton("Add Evidence");
        addEvidenceButton.addActionListener(event -> addEvidence());
        JButton verifyButton = new JButton("Verify Selected");
        verifyButton.addActionListener(event -> verifySelectedEvidence());
        JButton exportButton = new JButton("Export PDF Report");
        exportButton.addActionListener(event -> exportReport());
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(event -> refreshCases());
        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(event -> logout());

        actions.add(newCaseButton);
        actions.add(addEvidenceButton);
        actions.add(verifyButton);
        actions.add(exportButton);
        actions.add(refreshButton);
        actions.add(logoutButton);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JSplitPane buildContent() {
        JScrollPane caseScrollPane = new JScrollPane(caseList);
        caseScrollPane.setBorder(BorderFactory.createTitledBorder("Cases"));

        JPanel rightPanel = new JPanel(new BorderLayout(8, 8));
        caseDetailsArea.setEditable(false);
        caseDetailsArea.setLineWrap(true);
        caseDetailsArea.setWrapStyleWord(true);
        JScrollPane detailsScroll = new JScrollPane(caseDetailsArea);
        detailsScroll.setBorder(BorderFactory.createTitledBorder("Case Details"));
        detailsScroll.setPreferredSize(new Dimension(300, 180));

        JScrollPane evidenceScroll = new JScrollPane(evidenceTable);
        evidenceScroll.setBorder(BorderFactory.createTitledBorder("Evidence Timeline"));

        JScrollPane logScroll = new JScrollPane(logTable);
        logScroll.setBorder(BorderFactory.createTitledBorder("Verification Audit"));

        JPanel tablesPanel = new JPanel(new GridLayout(2, 1, 8, 8));
        tablesPanel.add(evidenceScroll);
        tablesPanel.add(logScroll);

        rightPanel.add(detailsScroll, BorderLayout.NORTH);
        rightPanel.add(tablesPanel, BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, caseScrollPane, rightPanel);
        splitPane.setResizeWeight(0.25);
        return splitPane;
    }

    private void refreshCases() {
        List<CaseRecord> cases = service.getCasesForUser(user);
        CaseRecord selected = caseList.getSelectedValue();
        caseListModel.clear();
        for (CaseRecord caseRecord : cases) {
            caseListModel.addElement(caseRecord);
        }
        if (selected != null) {
            caseList.setSelectedValue(selected, true);
        }
        if (caseListModel.getSize() > 0 && caseList.getSelectedIndex() == -1) {
            caseList.setSelectedIndex(0);
        } else {
            refreshCaseDetails();
        }
    }

    private void refreshCaseDetails() {
        CaseRecord caseRecord = caseList.getSelectedValue();
        if (caseRecord == null) {
            caseDetailsArea.setText("Create a case to start storing evidence.");
            resetTable(evidenceTableModel);
            resetTable(logTableModel);
            return;
        }

        caseDetailsArea.setText("""
                Title: %s
                Type: %s
                Created: %s

                Description:
                %s
                """.formatted(
                caseRecord.getTitle(),
                caseRecord.getType(),
                FORMATTER.format(caseRecord.getCreatedAt()),
                caseRecord.getDescription().isBlank() ? "No description provided." : caseRecord.getDescription()));

        resetTable(evidenceTableModel);
        for (EvidenceRecord evidenceRecord : service.getEvidenceForCase(caseRecord)) {
            evidenceTableModel.addRow(new Object[] {
                    evidenceRecord.getOriginalFileName(),
                    evidenceRecord.getSha256Hash(),
                    FORMATTER.format(evidenceRecord.getUploadedAt()),
                    evidenceRecord.getSizeBytes()
            });
        }
        if (evidenceTableModel.getRowCount() > 0) {
            evidenceTable.setRowSelectionInterval(0, 0);
        } else {
            resetTable(logTableModel);
        }
    }

    private void refreshLogs() {
        resetTable(logTableModel);
        EvidenceRecord selectedEvidence = getSelectedEvidence();
        if (selectedEvidence == null) {
            return;
        }
        for (VerificationLog log : service.getVerificationLogsForEvidence(selectedEvidence)) {
            logTableModel.addRow(new Object[] {
                    log.getAttemptedFileName(),
                    log.isMatch() ? "MATCH" : "MISMATCH",
                    FORMATTER.format(log.getVerifiedAt()),
                    log.getAttemptedHash()
            });
        }
    }

    private void createCase() {
        JTextField titleField = new JTextField();
        JTextField typeField = new JTextField();
        JTextArea descriptionArea = new JTextArea(6, 24);
        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);

        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(new JLabel("Case Title"));
        form.add(titleField);
        form.add(new JLabel("Case Type"));
        form.add(typeField);
        form.add(new JLabel("Description"));
        form.add(descriptionScroll);

        int result = JOptionPane.showConfirmDialog(this, form, "Create New Case",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            service.createCase(user, titleField.getText(), typeField.getText(), descriptionArea.getText());
            refreshCases();
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    private void addEvidence() {
        CaseRecord caseRecord = caseList.getSelectedValue();
        if (caseRecord == null) {
            showError("Create or select a case first.");
            return;
        }

        JFileChooser chooser = new JFileChooser();
        int selection = chooser.showOpenDialog(this);
        if (selection != JFileChooser.APPROVE_OPTION) {
            return;
        }

        String description = JOptionPane.showInputDialog(this, "Evidence description (optional):");
        try {
            EvidenceRecord evidenceRecord = service.addEvidence(caseRecord, chooser.getSelectedFile().toPath(), description);
            refreshCaseDetails();
            selectEvidence(evidenceRecord);
        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    private void verifySelectedEvidence() {
        EvidenceRecord evidenceRecord = getSelectedEvidence();
        if (evidenceRecord == null) {
            showError("Select an evidence record to verify.");
            return;
        }

        JFileChooser chooser = new JFileChooser();
        int selection = chooser.showOpenDialog(this);
        if (selection != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            VerificationLog log = service.verifyEvidence(evidenceRecord, chooser.getSelectedFile().toPath());
            refreshLogs();
            String message = log.isMatch()
                    ? "Verification successful. The file hash matches the stored evidence."
                    : "Verification failed. The file hash does not match the stored evidence.";
            JOptionPane.showMessageDialog(this, message, "Verification Result", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    private void exportReport() {
        CaseRecord caseRecord = caseList.getSelectedValue();
        if (caseRecord == null) {
            showError("Select a case to export.");
            return;
        }

        try {
            Path reportPath = service.exportCaseReport(caseRecord);
            JOptionPane.showMessageDialog(this, "Report saved to:\n" + reportPath.toAbsolutePath(), "Export Complete",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    private void logout() {
        dispose();
        loginFrame.setVisible(true);
    }

    private EvidenceRecord getSelectedEvidence() {
        int row = evidenceTable.getSelectedRow();
        CaseRecord caseRecord = caseList.getSelectedValue();
        if (row < 0 || caseRecord == null) {
            return null;
        }
        List<EvidenceRecord> evidenceRecords = service.getEvidenceForCase(caseRecord);
        if (row >= evidenceRecords.size()) {
            return null;
        }
        return evidenceRecords.get(row);
    }

    private void selectEvidence(EvidenceRecord evidenceRecord) {
        List<EvidenceRecord> records = service.getEvidenceForCase(caseList.getSelectedValue());
        for (int index = 0; index < records.size(); index++) {
            if (records.get(index).getId().equals(evidenceRecord.getId())) {
                evidenceTable.setRowSelectionInterval(index, index);
                break;
            }
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "ProofVault", JOptionPane.ERROR_MESSAGE);
    }

    private void resetTable(DefaultTableModel model) {
        model.setRowCount(0);
    }
}
