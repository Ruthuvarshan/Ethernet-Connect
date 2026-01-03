package utils;

/**
 * Interface for tracking file transfer progress
 */
public interface TransferProgress {
    
    /**
     * Called to update transfer progress
     * @param percentage Completion percentage (0-100)
     * @param message Status message
     */
    void updateProgress(int percentage, String message);
}
