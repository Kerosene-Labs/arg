package io.kerosenelabs.arg.exception;

/** Invalid command-line input. The application owns presentation and the process exit code. */
public final class UsageException extends IllegalArgumentException {
    public UsageException(String message) {
        super(message);
    }

    public UsageException(String message, Throwable cause) {
        super(message, cause);
    }
}
