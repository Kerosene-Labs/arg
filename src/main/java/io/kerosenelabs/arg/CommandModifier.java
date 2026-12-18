package io.kerosenelabs.arg;

import lombok.Getter;

import java.util.Objects;

/** A flag, or an option that consumes the next argument. Names omit the leading "--". */
@Getter
public class CommandModifier {
    private final String name;
    private final String description;
    private final String valueName;
    private final String value;

    public CommandModifier(String name, String description) {
        this(name, description, null, null);
    }

    public CommandModifier(String name, String description, String valueName) {
        this(name, description, Objects.requireNonNull(valueName), null);
    }

    private CommandModifier(String name, String description, String valueName, String value) {
        this.name = Objects.requireNonNull(name);
        this.description = Objects.requireNonNull(description);
        this.valueName = valueName;
        this.value = value;
    }

    CommandModifier withValue(String input) {
        return new CommandModifier(name, description, valueName, input);
    }
}
