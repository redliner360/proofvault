package proofvault.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import proofvault.model.User;
import proofvault.service.ProofVaultService;

public class LoginFrame extends JFrame {
    private final ProofVaultService service;
    private final JTextField emailField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JTextField registerNameField = new JTextField();
    private final JTextField registerEmailField = new JTextField();
    private final JPasswordField registerPasswordField = new JPasswordField();

    public LoginFrame(ProofVaultService service) {
        this.service = service;

        setTitle("ProofVault");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(new Dimension(720, 340));
        setLocationRelativeTo(null);
        setLayout(new GridLayout(1, 2, 16, 16));

        add(buildLoginPanel());
        add(buildRegisterPanel());
    }

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createTitledBorder("Login"));

        JPanel form = new JPanel(new GridLayout(4, 1, 8, 8));
        form.add(labeledField("Email", emailField));
        form.add(labeledField("Password", passwordField));

        JButton loginButton = new JButton("Login");
        loginButton.addActionListener(event -> handleLogin());
        form.add(loginButton);

        panel.add(form, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildRegisterPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createTitledBorder("Create Account"));

        JPanel form = new JPanel(new GridLayout(5, 1, 8, 8));
        form.add(labeledField("Name", registerNameField));
        form.add(labeledField("Email", registerEmailField));
        form.add(labeledField("Password", registerPasswordField));

        JButton registerButton = new JButton("Register");
        registerButton.addActionListener(event -> handleRegister());
        form.add(registerButton);

        panel.add(form, BorderLayout.CENTER);
        return panel;
    }

    private JPanel labeledField(String label, javax.swing.JComponent field) {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.add(new JLabel(label), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private void handleLogin() {
        try {
            User user = service.login(emailField.getText(), new String(passwordField.getPassword()));
            DashboardFrame dashboardFrame = new DashboardFrame(service, user, this);
            dashboardFrame.setVisible(true);
            setVisible(false);
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Login Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleRegister() {
        try {
            service.registerUser(
                    registerNameField.getText(),
                    registerEmailField.getText(),
                    new String(registerPasswordField.getPassword()));
            JOptionPane.showMessageDialog(this, "Account created. You can log in now.", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
            registerNameField.setText("");
            registerEmailField.setText("");
            registerPasswordField.setText("");
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Registration Failed",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
