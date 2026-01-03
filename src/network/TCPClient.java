package network;

import utils.TransferProgress;
import utils.FileUtils;

import java.io.*;
import java.net.*;

/**
 * TCP Client for sending files
 */
public class TCPClient {
    
    private String serverHost;
    private int serverPort;
    private int connectionTimeout = 30000; // 30 seconds
    private int readTimeout = 60000; // 60 seconds
    
    public TCPClient(String serverHost, int serverPort) {
        this.serverHost = serverHost;
        this.serverPort = serverPort;
    }
    
    /**
     * Send file to server
     */
    public void sendFile(File file, TransferProgress progress) throws Exception {
        FileUtils.validateFile(file);
        
        if (progress != null) {
            progress.updateProgress(0, "Connecting to server...");
        }
        
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(serverHost, serverPort), connectionTimeout);
            socket.setSoTimeout(readTimeout);
            
            if (progress != null) {
                progress.updateProgress(10, "Connected to " + serverHost + ":" + serverPort);
            }
            
            try (DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
                 DataInputStream dis = new DataInputStream(socket.getInputStream());
                 FileInputStream fis = new FileInputStream(file);
                 BufferedInputStream bis = new BufferedInputStream(fis)) {
                
                // Send file metadata
                dos.writeUTF(file.getName());
                dos.writeLong(file.length());
                dos.flush();
                
                if (progress != null) {
                    progress.updateProgress(20, "Sending file: " + file.getName());
                }
                
                // Send file content
                long fileSize = file.length();
                long bytesSent = 0;
                byte[] buffer = new byte[8192];
                int bytesRead;
                
                while ((bytesRead = bis.read(buffer)) != -1) {
                    dos.write(buffer, 0, bytesRead);
                    bytesSent += bytesRead;
                    
                    int percentage = 20 + (int) ((bytesSent * 70) / fileSize);
                    if (progress != null) {
                        progress.updateProgress(percentage, 
                            String.format("Sent: %s / %s", 
                                FileUtils.formatFileSize(bytesSent),
                                FileUtils.formatFileSize(fileSize)));
                    }
                }
                
                dos.flush();
                
                if (progress != null) {
                    progress.updateProgress(95, "File sent. Waiting for confirmation...");
                }
                
                // Wait for server confirmation
                boolean success = dis.readBoolean();
                if (!success) {
                    throw new IOException("Server reported transfer failure");
                }
                
                if (progress != null) {
                    progress.updateProgress(100, "File sent successfully!");
                }
            }
        }
    }
    
    /**
     * Test connection to server
     */
    public boolean testConnection() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(serverHost, serverPort), connectionTimeout);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
    
    /**
     * Set connection timeout
     */
    public void setConnectionTimeout(int timeoutMs) {
        this.connectionTimeout = timeoutMs;
    }
    
    /**
     * Set read timeout
     */
    public void setReadTimeout(int timeoutMs) {
        this.readTimeout = timeoutMs;
    }
    
    /**
     * Get server host
     */
    public String getServerHost() {
        return serverHost;
    }
    
    /**
     * Get server port
     */
    public int getServerPort() {
        return serverPort;
    }
    
    /**
     * Main method for standalone client
     */
    public static void main(String[] args) {
        if (args.length < 3) {
            System.out.println("Usage: TCPClient <server_host> <server_port> <file_path>");
            System.exit(1);
        }
        
        String serverHost = args[0];
        int serverPort;
        String filePath = args[2];
        
        try {
            serverPort = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            System.err.println("Invalid port number: " + args[1]);
            System.exit(1);
            return;
        }
        
        File file = new File(filePath);
        if (!file.exists()) {
            System.err.println("File not found: " + filePath);
            System.exit(1);
        }
        
        TCPClient client = new TCPClient(serverHost, serverPort);
        
        try {
            System.out.println("Testing connection...");
            if (!client.testConnection()) {
                System.err.println("Cannot connect to server " + serverHost + ":" + serverPort);
                System.exit(1);
            }
            
            System.out.println("Connection successful. Sending file...");
            
            client.sendFile(file, new TransferProgress() {
                @Override
                public void updateProgress(int percentage, String message) {
                    System.out.println("[" + percentage + "%] " + message);
                }
            });
            
            System.out.println("File transfer completed successfully!");
            
        } catch (Exception e) {
            System.err.println("Transfer failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
