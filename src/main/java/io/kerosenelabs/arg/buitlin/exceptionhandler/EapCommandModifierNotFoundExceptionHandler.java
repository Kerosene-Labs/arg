package io.kerosenelabs.arg.buitlin.exceptionhandler;

import io.kerosenelabs.arg.ExceptionHandler;
import io.kerosenelabs.arg.exception.CommandModifierNotFoundException;
import io.kerosenelabs.arg.util.ColorLogger;

/** Report an unregistered command modifier. */
public class EapCommandModifierNotFoundExceptionHandler extends ExceptionHandler<CommandModifierNotFoundException> {
    public EapCommandModifierNotFoundExceptionHandler() {
        super(CommandModifierNotFoundException.class);
    }

    @Override
    public void execute(Exception exception) {
        ColorLogger.severe(exception.getMessage());
    }
}
