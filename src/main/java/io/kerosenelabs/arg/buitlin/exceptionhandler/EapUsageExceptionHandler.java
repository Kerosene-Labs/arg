package io.kerosenelabs.arg.buitlin.exceptionhandler;

import io.kerosenelabs.arg.ExceptionHandler;
import io.kerosenelabs.arg.exception.UsageException;
import io.kerosenelabs.arg.util.ColorLogger;

public class EapUsageExceptionHandler extends ExceptionHandler<UsageException> {
    public EapUsageExceptionHandler() {
        super(UsageException.class);
    }

    @Override
    public void execute(Exception exception) {
        ColorLogger.severe(exception.getMessage());
    }
}
