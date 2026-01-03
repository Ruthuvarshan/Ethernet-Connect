package network;

import utils.TransferProgress;
import utils.FileUtils;

import java.io.*;
import java.net.*;

/**
 * Handles file transfer over Ethernet using TCP sockets
 */
public class NetworkTransfer {
    
    private static final int BUFFER_SIZE = 8192;
    private static final int CONNECTION_TIMEOUT = 30000; // 30 seconds
    private static final int READ_TIMEOUT = 60000; // 60 seconds
    
    /**
     * Transfer file over network
     * @param sourceFile Source file to transfer
     * @param destinationFileName Destination filename
     * @param targetIP Target IP address
     * @param port Target port
     * @param progress Progress callback
     * @throws Exception If transfer fails
     */
    public void transferFile(File sourceFile, String destinationFileName, 
                           String targetIP, int port, TransferProgress progress) throws Exception {
        
        FileUtils.validateFile(sourceFile);
        
        if (progress != null) {
            progress.updateProgress(0, "Validating source file...");
        }
        
        // Check if we should act as client (send file) or server (receive file)
        if (isServerMode(targetIP)) {
            startServer(port, destinationFileName, progress);
        } else {
            sendFileToServer(sourceFile, targetIP, port, progress);
        }
    }
    
    /**
     * Determine if we should run in server mode
     */
    private boolean isServerMode(String targetIP) {
        return targetIP.equals("localhost") || targetIP.equals("127.0.0.1") || 
               targetIP.equals(getLocalIPAddress());
    }
    
    /**
     * Get local IP address
     */
    private String getLocalIPAddress() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            return "127.0.0.1";
        }
    }
    
    /**
     * Start server to receive files
     */
    private void startServer(int port, String destinationFileName, TransferProgress progress) throws Exception {
        if (progress != null) {
            progress.updateProgress(10, "Starting server on port " + port + "...");
        }
        
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            serverSocket.setSoTimeout(CONNECTION_TIMEOUT);
            
            if (progress != null) {
                progress.updateProgress(20, "Waiting for client connection...");
            }
            
            try (Socket clientSocket = serverSocket.accept()) {
                receiveFile(clientSocket, destinationFileName, progress);
            }
        }
    }
    
    /**
     * Send file to server
     */
    private void sendFileToServer(File sourceFile, String targetIP, int port, TransferProgress progress) throws Exception {
        if (progress != null) {
            progress.updateProgress(10, "Connecting to " + targetIP + ":" + port + "...");
        }
        
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(targetIP, port), CONNECTION_TIMEOUT);
            socket.setSoTimeout(READ_TIMEOUT);
            
            if (progress != null) {
                progress.updateProgress(20, "Connected. Sending file...");
            }
            
            sendFile(socket, sourceFile, progress);
        }
    }
    
    /**
     * Send file through socket
     */
    private void sendFile(Socket socket, File sourceFile, TransferProgress progress) throws IOException {
        try (DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
             FileInputStream fis = new FileInputStream(sourceFile);
             BufferedInputStream bis = new BufferedInputStream(fis)) {
            
            // Send file metadata
            dos.writeUTF(sourceFile.getName());
            dos.writeLong(sourceFile.length());
            dos.flush();
            
            // Send file content
            long fileSize = sourceFile.length();
            long bytesTransferred = 0;
            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            
            while ((bytesRead = bis.read(buffer)) != -1) {
                dos.write(buffer, 0, bytesRead);
                bytesTransferred += bytesRead;
                
                int percentage = 20 + (int) ((bytesTransferred * 70) / fileSize);
                if (progress != null) {
                    progress.updateProgress(percentage, 
                        String.format("Sent: %s / %s", 
                            FileUtils.formatFileSize(bytesTransferred),
                            FileUtils.formatFileSize(fileSize)));
                }
            }
            
            dos.flush();
            
            if (progress != null) {
                progress.updateProgress(95, "File sent successfully. Waiting for confirmation...");
            }
            
            // Wait for confirmation
            try (DataInputStream dis = new DataInputStream(socket.getInputStream())) {
                boolean success = dis.readBoolean();
                if (!success) {
                    throw new IOException("Server reported transfer failure");
                }
            }
        }
    }
    
    /**
     * Receive file through socket
     */
    private void receiveFile(Socket socket, String destinationFileName, TransferProgress progress) throws IOException {
        try (DataInputStream dis = new DataInputStream(socket.getInputStream())) {
            
            // Receive file metadata
            String originalFileName = dis.readUTF();
            long fileSize = dis.readLong();
            
            if (progress != null) {
                progress.updateProgress(30, "Receiving file: " + originalFileName + 
                    " (" + FileUtils.formatFileSize(fileSize) + ")");
            }
            
            // Create destination file
            File destinationFile = new File(destinationFileName.isEmpty() ? originalFileName : destinationFileName);
            
            try (FileOutputStream fos = new FileOutputStream(destinationFile);
                 BufferedOutputStream bos = new BufferedOutputStream(fos)) {
                
                long bytesReceived = 0;
                byte[] buffer = new byte[BUFFER_SIZE];
                int bytesRead;
                
                while (bytesReceived < fileSize && (bytesRead = dis.read(buffer)) != -1) {
                    int bytesToWrite = (int) Math.min(bytesRead, fileSize - bytesReceived);
                    bos.write(buffer, 0, bytesToWrite);
                    bytesReceived += bytesToWrite;
                    
                    int percentage = 30 + (int) ((bytesReceived * 60) / fileSize);
                    if (progress != null) {
                        progress.updateProgress(percentage, 
                            String.format("Received: %s / %s", 
                                FileUtils.formatFileSize(bytesReceived),
                                FileUtils.formatFileSize(fileSize)));
                    }
                }
                
                if (bytesReceived != fileSize) {
                    throw new IOException("File size mismatch. Expected: " + fileSize + ", received: " + bytesReceived);
                }
            }
            
            // Send confirmation
            try (DataOutputStream dos = new DataOutputStream(socket.getOutputStream())) {
                dos.writeBoolean(true);
                dos.flush();
            }
            
            if (progress != null) {
                progress.updateProgress(100, "File received successfully: " + destinationFile.getAbsolutePath());
            }
        }
    }
    
    /**
     * Test network connectivity
     */
    public static boolean testConnection(String host, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
    
    /**
     * Get available port
     */
    public static int findAvailablePort(int startPort) {
        for (int port = startPort; port <= startPort + 100; port++) {
            try (ServerSocket serverSocket = new ServerSocket(port)) {
                serverSocket.getLocalPort(); // Use the socket to avoid warning
                return port;
            } catch (IOException e) {
                // Port not available, try next
            }
        }
        throw new RuntimeException("No available ports found");
    }
}
