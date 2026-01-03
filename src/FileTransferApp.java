import gui.FileTransferGUI;
import javax.swing.*;

/**
 * Main class for the File Transfer Application
 * Supports file transfer over Ethernet and USB connections
 */
public class FileTransferApp {
    
    public static void main(String[] args) {
        // Set system look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeel());
        } catch (Exception e) {
            System.err.println("Error setting look and feel: " + e.getMessage());
        }
        
        // Start the GUI application
        SwingUtilities.invokeLater(() -> {
            try {
                FileTransferGUI gui = new FileTransferGUI();
                gui.setVisible(true);
            } catch (Exception e) {
                System.err.println("Error starting application: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
}
