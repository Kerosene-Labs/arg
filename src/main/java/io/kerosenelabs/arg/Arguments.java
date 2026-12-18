package io.kerosenelabs.arg;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The values bound by one invocation. Parsing never mutates a command's declarations. */
public record Arguments(Map<String, String> positionals, List<CommandModifier> modifiers) {
    public Arguments {
        positionals = Map.copyOf(positionals);
        modifiers = List.copyOf(modifiers);
    }

    public String argument(String name) {
        String value = positionals.get(name);
        if (value == null) {
            throw new IllegalArgumentException("Undeclared argument: " + name);
        }
        return value;
    }

    public boolean has(String name) {
        return modifiers.stream().anyMatch(modifier -> modifier.getName().equals(name));
    }

    public Optional<String> value(String name) {
        return modifiers.stream().filter(modifier -> modifier.getName().equals(name))
                .findFirst().map(CommandModifier::getValue);
    }
}
