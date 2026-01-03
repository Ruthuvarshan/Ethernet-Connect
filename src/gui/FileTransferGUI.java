package gui;

import network.NetworkTransfer;
import usb.USBTransfer;
import utils.TransferProgress;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;

/**
 * GUI interface for the File Transfer Application
 */
public class FileTransferGUI extends JFrame {
    
    private JPanel mainPanel;
    private JRadioButton ethernetRadio;
    private JRadioButton usbRadio;
    private ButtonGroup transferModeGroup;
    private JTextField ipAddressField;
    private JTextField portField;
    private JTextField usbPathField;
    private JButton browseSourceButton;
    private JButton browseDestButton;
    private JButton transferButton;
    private JTextArea logArea;
    private JProgressBar progressBar;
    private JLabel statusLabel;
    
    private File selectedSourceFile;
    private String destinationPath;
    
    public FileTransferGUI() {
        initializeComponents();
        setupLayout();
        setupEventHandlers();
        
        setTitle("File Transfer Application - Ethernet & USB");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(600, 500);
        setLocationRelativeTo(null);
    }
    
    private void initializeComponents() {
        mainPanel = new JPanel();
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        // Transfer mode selection
        ethernetRadio = new JRadioButton("Ethernet Transfer", true);
        usbRadio = new JRadioButton("USB Transfer");
        transferModeGroup = new ButtonGroup();
        transferModeGroup.add(ethernetRadio);
        transferModeGroup.add(usbRadio);
        
        // Network settings
        ipAddressField = new JTextField("localhost", 15);
        portField = new JTextField("8080", 8);
        
        // USB settings
        usbPathField = new JTextField(20);
        
        // File selection
        browseSourceButton = new JButton("Select Source File");
        browseDestButton = new JButton("Select Destination");
        transferButton = new JButton("Start Transfer");
        transferButton.setEnabled(false);
        
        // Progress and logging
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        statusLabel = new JLabel("Ready");
        logArea = new JTextArea(8, 40);
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
    }
    
    private void setupLayout() {
        setLayout(new BorderLayout());
        
        // Main panel with BoxLayout
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        
        // Transfer mode panel
        JPanel modePanel = createTitledPanel("Transfer Mode");
        modePanel.add(ethernetRadio);
        modePanel.add(usbRadio);
        mainPanel.add(modePanel);
        
        // Network settings panel
        JPanel networkPanel = createTitledPanel("Network Settings");
        networkPanel.add(new JLabel("IP Address:"));
        networkPanel.add(ipAddressField);
        networkPanel.add(Box.createHorizontalStrut(10));
        networkPanel.add(new JLabel("Port:"));
        networkPanel.add(portField);
        mainPanel.add(networkPanel);
        
        // USB settings panel
        JPanel usbPanel = createTitledPanel("USB Settings");
        usbPanel.add(new JLabel("USB Path:"));
        usbPanel.add(usbPathField);
        usbPanel.add(Box.createHorizontalStrut(10));
        JButton browseUSBButton = new JButton("Browse");
        browseUSBButton.addActionListener(e -> browseUSBPath());
        usbPanel.add(browseUSBButton);
        mainPanel.add(usbPanel);
        
        // File selection panel
        JPanel filePanel = createTitledPanel("File Selection");
        filePanel.setLayout(new GridLayout(2, 2, 10, 10));
        filePanel.add(new JLabel("Source File:"));
        filePanel.add(browseSourceButton);
        filePanel.add(new JLabel("Destination:"));
        filePanel.add(browseDestButton);
        mainPanel.add(filePanel);
        
        // Transfer panel
        JPanel transferPanel = new JPanel(new FlowLayout());
        transferPanel.add(transferButton);
        mainPanel.add(transferPanel);
        
        // Progress panel
        JPanel progressPanel = createTitledPanel("Progress");
        progressPanel.setLayout(new BoxLayout(progressPanel, BoxLayout.Y_AXIS));
        progressPanel.add(statusLabel);
        progressPanel.add(Box.createVerticalStrut(5));
        progressPanel.add(progressBar);
        mainPanel.add(progressPanel);
        
        // Log panel
        JPanel logPanel = createTitledPanel("Transfer Log");
        logPanel.add(new JScrollPane(logArea));
        
        add(mainPanel, BorderLayout.CENTER);
        add(logPanel, BorderLayout.SOUTH);
    }
    
    private JPanel createTitledPanel(String title) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createTitledBorder(title));
        return panel;
    }
    
    private void setupEventHandlers() {
        ethernetRadio.addActionListener(e -> toggleTransferMode());
        usbRadio.addActionListener(e -> toggleTransferMode());
        
        browseSourceButton.addActionListener(this::browseSourceFile);
        browseDestButton.addActionListener(this::browseDestination);
        transferButton.addActionListener(this::startTransfer);
    }
    
    private void toggleTransferMode() {
        boolean isEthernet = ethernetRadio.isSelected();
        ipAddressField.setEnabled(isEthernet);
        portField.setEnabled(isEthernet);
        usbPathField.setEnabled(!isEthernet);
    }
    
    private void browseSourceFile(ActionEvent e) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Source File");
        
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            selectedSourceFile = fileChooser.getSelectedFile();
            browseSourceButton.setText(selectedSourceFile.getName());
            checkTransferReady();
        }
    }
    
    private void browseDestination(ActionEvent e) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Destination");
        
        if (ethernetRadio.isSelected()) {
            // For ethernet, we just need a filename
            String filename = JOptionPane.showInputDialog(this, 
                "Enter destination filename:", "Destination", 
                JOptionPane.QUESTION_MESSAGE);
            if (filename != null && !filename.trim().isEmpty()) {
                destinationPath = filename;
                browseDestButton.setText(filename);
                checkTransferReady();
            }
        } else {
            // For USB, select directory
            fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            int result = fileChooser.showOpenDialog(this);
            if (result == JFileChooser.APPROVE_OPTION) {
                destinationPath = fileChooser.getSelectedFile().getAbsolutePath();
                browseDestButton.setText(fileChooser.getSelectedFile().getName());
                checkTransferReady();
            }
        }
    }
    
    private void browseUSBPath() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fileChooser.setDialogTitle("Select USB Drive");
        
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            usbPathField.setText(fileChooser.getSelectedFile().getAbsolutePath());
        }
    }
    
    private void checkTransferReady() {
        boolean ready = selectedSourceFile != null && destinationPath != null;
        transferButton.setEnabled(ready);
    }
    
    private void startTransfer(ActionEvent e) {
        if (selectedSourceFile == null || destinationPath == null) {
            JOptionPane.showMessageDialog(this, "Please select source file and destination.", 
                "Missing Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        transferButton.setEnabled(false);
        progressBar.setValue(0);
        statusLabel.setText("Starting transfer...");
        logArea.setText("");
        
        // Create and start transfer in background thread
        SwingWorker<Void, String> transferWorker = new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() throws Exception {
                try {
                    if (ethernetRadio.isSelected()) {
                        performEthernetTransfer();
                    } else {
                        performUSBTransfer();
                    }
                } catch (Exception ex) {
                    publish("Error: " + ex.getMessage());
                    throw ex;
                }
                return null;
            }
            
            @Override
            protected void process(java.util.List<String> chunks) {
                for (String message : chunks) {
                    logArea.append(message + "\n");
                    logArea.setCaretPosition(logArea.getDocument().getLength());
                }
            }
            
            @Override
            protected void done() {
                transferButton.setEnabled(true);
                try {
                    get(); // Check for exceptions
                    statusLabel.setText("Transfer completed successfully");
                    progressBar.setValue(100);
                    publish("Transfer completed successfully!");
                } catch (Exception ex) {
                    statusLabel.setText("Transfer failed");
                    publish("Transfer failed: " + ex.getMessage());
                    JOptionPane.showMessageDialog(FileTransferGUI.this, 
                        "Transfer failed: " + ex.getMessage(), 
                        "Transfer Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        
        transferWorker.execute();
    }
    
    private void performEthernetTransfer() throws Exception {
        String ipAddress = ipAddressField.getText().trim();
        int port = Integer.parseInt(portField.getText().trim());
        
        NetworkTransfer networkTransfer = new NetworkTransfer();
        TransferProgress progress = new TransferProgress() {
            @Override
            public void updateProgress(int percentage, String message) {
                SwingUtilities.invokeLater(() -> {
                    progressBar.setValue(percentage);
                    statusLabel.setText(message);
                    logArea.append(message + "\n");
                    logArea.setCaretPosition(logArea.getDocument().getLength());
                });
            }
        };
        
        networkTransfer.transferFile(selectedSourceFile, destinationPath, ipAddress, port, progress);
    }
    
    private void performUSBTransfer() throws Exception {
        String usbPath = usbPathField.getText().trim();
        if (usbPath.isEmpty()) {
            throw new IllegalArgumentException("USB path not specified");
        }
        
        USBTransfer usbTransfer = new USBTransfer();
        TransferProgress progress = new TransferProgress() {
            @Override
            public void updateProgress(int percentage, String message) {
                SwingUtilities.invokeLater(() -> {
                    progressBar.setValue(percentage);
                    statusLabel.setText(message);
                    logArea.append(message + "\n");
                    logArea.setCaretPosition(logArea.getDocument().getLength());
                });
            }
        };
        
        usbTransfer.transferFile(selectedSourceFile, usbPath, destinationPath, progress);
    }
}
