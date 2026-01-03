package utils;

import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Utility class for file operations
 */
public class FileUtils {
    
    private static final int BUFFER_SIZE = 8192; // 8KB buffer
    
    /**
     * Copy file with progress tracking
     * @param source Source file
     * @param destination Destination file
     * @param progress Progress callback
     * @throws IOException If file operation fails
     */
    public static void copyFileWithProgress(File source, File destination, TransferProgress progress) throws IOException {
        long fileSize = source.length();
        long bytesTransferred = 0;
        
        try (FileInputStream fis = new FileInputStream(source);
             BufferedInputStream bis = new BufferedInputStream(fis);
             FileOutputStream fos = new FileOutputStream(destination);
             BufferedOutputStream bos = new BufferedOutputStream(fos)) {
            
            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            
            while ((bytesRead = bis.read(buffer)) != -1) {
                bos.write(buffer, 0, bytesRead);
                bytesTransferred += bytesRead;
                
                int percentage = (int) ((bytesTransferred * 100) / fileSize);
                if (progress != null) {
                    progress.updateProgress(percentage, 
                        String.format("Transferred: %d/%d bytes (%.1f%%)", 
                            bytesTransferred, fileSize, (double) percentage));
                }
            }
        }
    }
    
    /**
     * Calculate MD5 hash of a file
     * @param file The file to hash
     * @return MD5 hash as hex string
     * @throws IOException If file cannot be read
     */
    public static String calculateMD5(File file) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            try (FileInputStream fis = new FileInputStream(file);
                 DigestInputStream dis = new DigestInputStream(fis, md)) {
                
                byte[] buffer = new byte[BUFFER_SIZE];
                while (dis.read(buffer) != -1) {
                    // Reading file to calculate digest
                }
            }
            
            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
            
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 algorithm not available", e);
        }
    }
    
    /**
     * Create directory if it doesn't exist
     * @param directory Directory to create
     * @throws IOException If directory cannot be created
     */
    public static void ensureDirectoryExists(File directory) throws IOException {
        if (!directory.exists()) {
            if (!directory.mkdirs()) {
                throw new IOException("Failed to create directory: " + directory.getAbsolutePath());
            }
        }
    }
    
    /**
     * Get human-readable file size
     * @param bytes File size in bytes
     * @return Formatted file size
     */
    public static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format("%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }
    
    /**
     * Validate if file exists and is readable
     * @param file File to validate
     * @throws IOException If file is not valid
     */
    public static void validateFile(File file) throws IOException {
        if (!file.exists()) {
            throw new IOException("File does not exist: " + file.getAbsolutePath());
        }
        if (!file.isFile()) {
            throw new IOException("Not a regular file: " + file.getAbsolutePath());
        }
        if (!file.canRead()) {
            throw new IOException("File is not readable: " + file.getAbsolutePath());
        }
    }
    
    /**
     * Custom DigestInputStream for MD5 calculation
     */
    private static class DigestInputStream extends FilterInputStream {
        private MessageDigest digest;
        
        public DigestInputStream(InputStream stream, MessageDigest digest) {
            super(stream);
            this.digest = digest;
        }
        
        @Override
        public int read() throws IOException {
            int b = super.read();
            if (b != -1) {
                digest.update((byte) b);
            }
            return b;
        }
        
        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int bytesRead = super.read(b, off, len);
            if (bytesRead != -1) {
                digest.update(b, off, bytesRead);
            }
            return bytesRead;
        }
    }
}
