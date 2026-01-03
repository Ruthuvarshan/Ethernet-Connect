package usb;

import utils.TransferProgress;
import utils.FileUtils;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles file transfer to USB mass storage devices
 */
public class USBTransfer {
    
    private static final long MIN_USB_SIZE = 1024 * 1024; // 1MB minimum for USB detection
    
    /**
     * Transfer file to USB device
     * @param sourceFile Source file to transfer
     * @param usbPath USB device path (drive letter on Windows, mount point on Unix)
     * @param destinationPath Destination path on USB (relative to USB root)
     * @param progress Progress callback
     * @throws Exception If transfer fails
     */
    public void transferFile(File sourceFile, String usbPath, String destinationPath, 
                           TransferProgress progress) throws Exception {
        
        FileUtils.validateFile(sourceFile);
        
        if (progress != null) {
            progress.updateProgress(0, "Validating USB device...");
        }
        
        File usbRoot = new File(usbPath);
        validateUSBDevice(usbRoot);
        
        if (progress != null) {
            progress.updateProgress(10, "USB device validated: " + usbPath);
        }
        
        // Create destination file path
        File destinationFile;
        if (destinationPath == null || destinationPath.isEmpty()) {
            destinationFile = new File(usbRoot, sourceFile.getName());
        } else {
            // If destinationPath is just a filename, use it directly
            // If it's a directory path, append source filename
            File destPath = new File(usbRoot, destinationPath);
            if (destinationPath.endsWith("/") || destinationPath.endsWith("\\")) {
                destinationFile = new File(destPath, sourceFile.getName());
            } else {
                // Check if destination exists and is a directory
                if (destPath.exists() && destPath.isDirectory()) {
                    destinationFile = new File(destPath, sourceFile.getName());
                } else {
                    destinationFile = destPath;
                }
            }
        }
        
        // Ensure destination directory exists
        File parentDir = destinationFile.getParentFile();
        if (parentDir != null) {
            FileUtils.ensureDirectoryExists(parentDir);
        }
        
        if (progress != null) {
            progress.updateProgress(20, "Copying file to USB device...");
        }
        
        // Check available space
        checkAvailableSpace(usbRoot, sourceFile);
        
        if (progress != null) {
            progress.updateProgress(25, "Starting file copy...");
        }
        
        // Copy file with progress
        FileUtils.copyFileWithProgress(sourceFile, destinationFile, new TransferProgress() {
            @Override
            public void updateProgress(int percentage, String message) {
                // Scale the progress to fit within 25-90% of total progress
                int scaledPercentage = 25 + (percentage * 65) / 100;
                if (progress != null) {
                    progress.updateProgress(scaledPercentage, message);
                }
            }
        });
        
        if (progress != null) {
            progress.updateProgress(90, "Verifying file integrity...");
        }
        
        // Verify file transfer
        verifyTransfer(sourceFile, destinationFile);
        
        if (progress != null) {
            progress.updateProgress(100, "File successfully transferred to: " + destinationFile.getAbsolutePath());
        }
    }
    
    /**
     * Validate that the path is a valid USB device
     */
    private void validateUSBDevice(File usbPath) throws IOException {
        if (!usbPath.exists()) {
            throw new IOException("USB device path does not exist: " + usbPath.getAbsolutePath());
        }
        
        if (!usbPath.isDirectory()) {
            throw new IOException("USB path is not a directory: " + usbPath.getAbsolutePath());
        }
        
        if (!usbPath.canWrite()) {
            throw new IOException("Cannot write to USB device: " + usbPath.getAbsolutePath());
        }
        
        // Additional validation for Windows drive letters
        if (System.getProperty("os.name").toLowerCase().contains("windows")) {
            String path = usbPath.getAbsolutePath();
            if (path.length() >= 2 && path.charAt(1) == ':') {
                // This looks like a Windows drive letter
                try {
                    long totalSpace = usbPath.getTotalSpace();
                    long usableSpace = usbPath.getUsableSpace();
                    
                    if (totalSpace == 0 || usableSpace == 0) {
                        throw new IOException("USB device appears to be invalid or not accessible");
                    }
                    
                    // Basic heuristic: if it's too small, it might not be a real USB drive
                    if (totalSpace < MIN_USB_SIZE) {
                        System.err.println("Warning: Device size (" + FileUtils.formatFileSize(totalSpace) + 
                            ") is very small for a USB device");
                    }
                } catch (SecurityException e) {
                    throw new IOException("Access denied to USB device: " + e.getMessage());
                }
            }
        }
    }
    
    /**
     * Check if there's enough space on the USB device
     */
    private void checkAvailableSpace(File usbDevice, File sourceFile) throws IOException {
        long availableSpace = usbDevice.getUsableSpace();
        long requiredSpace = sourceFile.length();
        
        if (availableSpace < requiredSpace) {
            throw new IOException(String.format(
                "Insufficient space on USB device. Required: %s, Available: %s",
                FileUtils.formatFileSize(requiredSpace),
                FileUtils.formatFileSize(availableSpace)
            ));
        }
        
        // Check for at least 10% extra space as buffer
        long bufferSpace = requiredSpace / 10;
        if (availableSpace < requiredSpace + bufferSpace) {
            System.err.println("Warning: Very little free space remaining after transfer");
        }
    }
    
    /**
     * Verify that the file was transferred correctly
     */
    private void verifyTransfer(File sourceFile, File destinationFile) throws IOException {
        if (!destinationFile.exists()) {
            throw new IOException("Destination file was not created");
        }
        
        if (sourceFile.length() != destinationFile.length()) {
            throw new IOException(String.format(
                "File size mismatch. Source: %d bytes, Destination: %d bytes",
                sourceFile.length(), destinationFile.length()
            ));
        }
        
        // Optional: Calculate and compare checksums for additional verification
        try {
            String sourceHash = FileUtils.calculateMD5(sourceFile);
            String destHash = FileUtils.calculateMD5(destinationFile);
            
            if (!sourceHash.equals(destHash)) {
                throw new IOException("File integrity check failed. MD5 checksums do not match.");
            }
        } catch (Exception e) {
            System.err.println("Warning: Could not verify file integrity: " + e.getMessage());
            // Don't fail the transfer for checksum verification issues
        }
    }
    
    /**
     * List available USB devices (Windows-specific implementation)
     */
    public static List<File> listUSBDevices() {
        List<File> usbDevices = new ArrayList<>();
        
        if (System.getProperty("os.name").toLowerCase().contains("windows")) {
            // Check drive letters from A to Z
            for (char drive = 'A'; drive <= 'Z'; drive++) {
                File driveFile = new File(drive + ":/");
                if (driveFile.exists() && driveFile.canWrite()) {
                    try {
                        // Basic check to see if it might be a removable drive
                        long totalSpace = driveFile.getTotalSpace();
                        if (totalSpace > 0 && totalSpace < 2L * 1024 * 1024 * 1024 * 1024) { // Less than 2TB
                            usbDevices.add(driveFile);
                        }
                    } catch (Exception e) {
                        // Skip drives that can't be accessed
                    }
                }
            }
        } else {
            // Unix-like systems: check common mount points
            String[] mountPoints = {"/media", "/mnt", "/Volumes"};
            for (String mountPoint : mountPoints) {
                File mountDir = new File(mountPoint);
                if (mountDir.exists() && mountDir.isDirectory()) {
                    File[] subDirs = mountDir.listFiles();
                    if (subDirs != null) {
                        for (File subDir : subDirs) {
                            if (subDir.isDirectory() && subDir.canWrite()) {
                                usbDevices.add(subDir);
                            }
                        }
                    }
                }
            }
        }
        
        return usbDevices;
    }
    
    /**
     * Get USB device info
     */
    public static String getUSBDeviceInfo(File usbDevice) {
        if (!usbDevice.exists()) {
            return "Device not accessible";
        }
        
        try {
            long totalSpace = usbDevice.getTotalSpace();
            long freeSpace = usbDevice.getFreeSpace();
            long usedSpace = totalSpace - freeSpace;
            
            return String.format("%s - Total: %s, Used: %s, Free: %s",
                usbDevice.getAbsolutePath(),
                FileUtils.formatFileSize(totalSpace),
                FileUtils.formatFileSize(usedSpace),
                FileUtils.formatFileSize(freeSpace)
            );
        } catch (Exception e) {
            return usbDevice.getAbsolutePath() + " - Error reading device info";
        }
    }
}
