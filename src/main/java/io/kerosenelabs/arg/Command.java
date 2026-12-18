package io.kerosenelabs.arg;

import io.kerosenelabs.arg.exception.CommandModifierNotFoundException;
import io.kerosenelabs.arg.exception.MalformedCommandModifierException;
import io.kerosenelabs.arg.exception.UsageException;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.function.Consumer;

/** A named action with required positional arguments and optional modifiers. */
public abstract class Command {
    @Getter private final String name;
    @Getter private final String helpText;
    @Getter private final List<CommandModifier> commandModifierList = new ArrayList<>();
    private final List<String> argumentNames = new ArrayList<>();

    public Command(String name, String helpText) {
        this.name = Objects.requireNonNull(name);
        this.helpText = Objects.requireNonNull(helpText);
    }

    /** Register a callback that can read both positional arguments and modifiers. */
    public static Command of(String name, String helpText, Consumer<Arguments> action) {
        Objects.requireNonNull(action);
        return new Command(name, helpText) {
            @Override
            public void execute(List<CommandModifier> modifiers) {
                execute(new Arguments(Map.of(), modifiers));
            }

            @Override
            protected void execute(Arguments arguments) {
                action.accept(arguments);
            }
        };
    }

    public Command argument(String name) {
        if (name.isBlank() || argumentNames.contains(name)) {
            throw new IllegalArgumentException("Expected a unique argument name: " + name);
        }
        argumentNames.add(name);
        return this;
    }

    public Command flag(String name, String description) {
        addCommandModifier(new CommandModifier(name, description));
        return this;
    }

    public Command option(String name, String valueName, String description) {
        addCommandModifier(new CommandModifier(name, description, valueName));
        return this;
    }

    public void addCommandModifier(CommandModifier modifier) {
        String name = modifier.getName();
        if (name.isBlank() || name.startsWith("-") || findModifier(name) != null) {
            throw new IllegalArgumentException("Expected a unique modifier name without dashes: " + name);
        }
        commandModifierList.add(modifier);
    }

    /** A plain synopsis for use in help text, without formatting or console output. */
    public String getUsage() {
        var usage = new StringJoiner(" ").add(name);
        argumentNames.forEach(usage::add);
        for (var modifier : commandModifierList) {
            String value = modifier.getValueName() == null ? "" : " " + modifier.getValueName();
            usage.add("[--" + modifier.getName() + value + "]");
        }
        return usage.toString();
    }

    private CommandModifier findModifier(String name) {
        for (CommandModifier modifier : commandModifierList) {
            if (modifier.getName().equals(name)) {
                return modifier;
            }
        }
        return null;
    }

    /** Bind the whole command before invoking user code. A standalone -- ends option parsing. */
    public void preExecute(String[] remainingArgs)
            throws MalformedCommandModifierException, CommandModifierNotFoundException {
        var positionals = new HashMap<String, String>();
        var modifiers = new ArrayList<CommandModifier>();
        var used = new HashSet<String>();
        boolean options = true;
        for (int i = 0; i < remainingArgs.length; i++) {
            String token = remainingArgs[i];
            if (options && token.equals("--")) {
                options = false;
            } else if (options && token.startsWith("--")) {
                CommandModifier modifier = findModifier(token.substring(2));
                if (modifier == null) {
                    throw new CommandModifierNotFoundException(token);
                }
                if (!used.add(modifier.getName())) {
                    throw new UsageException("Repeated option " + token + ".");
                }
                if (modifier.getValueName() != null) {
                    if (++i == remainingArgs.length || remainingArgs[i].startsWith("--")) {
                        throw new UsageException("Expected " + modifier.getValueName() + " after " + token + ".");
                    }
                    modifier = modifier.withValue(remainingArgs[i]);
                }
                modifiers.add(modifier);
            } else {
                if (argumentNames.isEmpty()) {
                    throw new MalformedCommandModifierException(token);
                }
                if (positionals.size() == argumentNames.size()) {
                    throw new UsageException("Unexpected extra argument for " + name + ".");
                }
                positionals.put(argumentNames.get(positionals.size()), token);
            }
        }
        if (positionals.size() < argumentNames.size()) {
            throw new UsageException("Missing argument " + argumentNames.get(positionals.size()) + ".");
        }
        execute(new Arguments(positionals, modifiers));
    }

    protected void execute(Arguments arguments) {
        execute(arguments.modifiers());
    }

    /** Original callback for commands that only use modifiers. */
    public abstract void execute(List<CommandModifier> commandModifiers);
}
