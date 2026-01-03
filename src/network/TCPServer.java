package network;

import java.io.*;
import java.net.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * TCP Server for receiving files
 */
public class TCPServer {
    
    private final int port;
    private ServerSocket serverSocket;
    private boolean running = false;
    private ExecutorService threadPool;
    
    public TCPServer(int port) {
        this.port = port;
        this.threadPool = Executors.newCachedThreadPool();
    }
    
    /**
     * Start the server
     */
    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        
        System.out.println("TCP Server started on port " + port);
        
        // Accept connections in a separate thread
        threadPool.submit(() -> {
            while (running && !serverSocket.isClosed()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    System.out.println("Client connected: " + clientSocket.getRemoteSocketAddress());
                    
                    // Handle each client in a separate thread
                    threadPool.submit(() -> handleClient(clientSocket));
                    
                } catch (IOException e) {
                    if (running) {
                        System.err.println("Error accepting client connection: " + e.getMessage());
                    }
                }
            }
        });
    }
    
    /**
     * Handle individual client connection
     */
    private void handleClient(Socket clientSocket) {
        try (DataInputStream dis = new DataInputStream(clientSocket.getInputStream());
             DataOutputStream dos = new DataOutputStream(clientSocket.getOutputStream())) {
            
            // Receive file metadata
            String fileName = dis.readUTF();
            long fileSize = dis.readLong();
            
            System.out.println("Receiving file: " + fileName + " (" + fileSize + " bytes)");
            
            // Create destination file in current directory
            File destinationFile = new File(fileName);
            
            // Receive file content
            try (FileOutputStream fos = new FileOutputStream(destinationFile);
                 BufferedOutputStream bos = new BufferedOutputStream(fos)) {
                
                byte[] buffer = new byte[8192];
                long bytesReceived = 0;
                int bytesRead;
                
                while (bytesReceived < fileSize && (bytesRead = dis.read(buffer)) != -1) {
                    int bytesToWrite = (int) Math.min(bytesRead, fileSize - bytesReceived);
                    bos.write(buffer, 0, bytesToWrite);
                    bytesReceived += bytesToWrite;
                    
                    // Print progress every 10%
                    if (bytesReceived % (fileSize / 10) == 0 || bytesReceived == fileSize) {
                        int percentage = (int) ((bytesReceived * 100) / fileSize);
                        System.out.println("Progress: " + percentage + "%");
                    }
                }
                
                if (bytesReceived != fileSize) {
                    throw new IOException("File size mismatch");
                }
            }
            
            // Send success confirmation
            dos.writeBoolean(true);
            dos.flush();
            
            System.out.println("File received successfully: " + destinationFile.getAbsolutePath());
            
        } catch (IOException e) {
            System.err.println("Error handling client: " + e.getMessage());
            try {
                DataOutputStream dos = new DataOutputStream(clientSocket.getOutputStream());
                dos.writeBoolean(false);
                dos.flush();
            } catch (IOException ex) {
                // Ignore
            }
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                // Ignore
            }
        }
    }
    
    /**
     * Stop the server
     */
    public void stop() {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                System.err.println("Error closing server socket: " + e.getMessage());
            }
        }
        if (threadPool != null) {
            threadPool.shutdown();
        }
        System.out.println("TCP Server stopped");
    }
    
    /**
     * Check if server is running
     */
    public boolean isRunning() {
        return running && serverSocket != null && !serverSocket.isClosed();
    }
    
    /**
     * Get server port
     */
    public int getPort() {
        return port;
    }
    
    /**
     * Main method for standalone server
     */
    public static void main(String[] args) {
        int port = 8080;
        
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port number: " + args[0]);
                System.exit(1);
            }
        }
        
        TCPServer server = new TCPServer(port);
        
        // Add shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        
        try {
            server.start();
            
            // Keep the main thread alive
            System.out.println("Press Ctrl+C to stop the server");
            while (server.isRunning()) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    break;
                }
            }
            
        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
            System.exit(1);
        }
    }
}
