# File Transfer Application

A Java application for transferring files over both Ethernet and USB connections.

## Features

- **Ethernet Transfer**: TCP/UDP socket-based file transfer over network
- **USB Transfer**: Mass storage device file transfer via USB
- **GUI Interface**: User-friendly interface for selecting transfer method
- **Progress Tracking**: Real-time transfer progress monitoring
- **Error Handling**: Robust error handling and recovery

## Project Structure

```
src/
├── FileTransferApp.java          # Main application class
├── gui/
│   └── FileTransferGUI.java      # GUI interface
├── network/
│   ├── NetworkTransfer.java     # Ethernet transfer implementation
│   ├── TCPServer.java           # TCP server for receiving files
│   └── TCPClient.java           # TCP client for sending files
├── usb/
│   └── USBTransfer.java         # USB transfer implementation
└── utils/
    ├── FileUtils.java           # File operation utilities
    └── TransferProgress.java    # Progress tracking
```

## Requirements

- Java 8 or higher
- Network connectivity for Ethernet transfers
- USB mass storage device for USB transfers

## Usage

1. Compile the Java files:
   ```
   javac -d . src/*.java src/gui/*.java src/network/*.java src/usb/*.java src/utils/*.java
   ```

2. Run the application:
   ```
   java FileTransferApp
   ```

3. Select transfer method (Ethernet or USB)
4. Choose files to transfer
5. Monitor transfer progress

## Network Transfer

- **TCP Mode**: Reliable file transfer with connection-oriented protocol
- **Port**: Default port 8080 (configurable)
- **Features**: File integrity checking, resume capability

## USB Transfer

- **Compatible**: Works with standard USB mass storage devices
- **Features**: Automatic device detection, file verification

## Building

To compile all source files:
```bash
javac -cp . src/**/*.java -d bin/
```

To run:
```bash
java -cp bin FileTransferApp
```
