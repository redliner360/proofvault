package proofvault;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import proofvault.service.ProofVaultService;
import proofvault.ui.LoginFrame;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            ProofVaultService service = new ProofVaultService();
            LoginFrame frame = new LoginFrame(service);
            frame.setVisible(true);
        });
    }
}
