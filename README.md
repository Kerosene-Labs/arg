# Argument Parser (Arg)

Arg is a Java 21 framework for command-line programs. Register top-level commands or group them in nested command containers. Commands can declare positional arguments, boolean flags and options with values.

## Install with Maven

Use the [GitHub Packages Maven registry](https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-apache-maven-registry) at `https://maven.pkg.github.com/kerosene-labs/arg`, or run `mvn clean install` on the matching tag to build locally.

```xml
<dependency>
    <groupId>io.kerosenelabs</groupId>
    <artifactId>arg</artifactId>
    <version>0.2.0</version>
</dependency>
```

## Define a command

```java
import io.kerosenelabs.arg.ArgumentParser;
import io.kerosenelabs.arg.Command;
import io.kerosenelabs.arg.exception.DuplicateCommandException;
import io.kerosenelabs.arg.exception.UsageException;

public class Archive {
    public static void main(String[] args) throws DuplicateCommandException {
        var parser = new ArgumentParser("archive", "Manage files");
        var copy = Command.of("copy", "Describe a file copy", input -> {
            String source = input.argument("source");
            String destination = input.argument("destination");
            String format = input.value("format").orElse("raw");
            boolean replace = input.has("replace");
            System.out.printf("%s -> %s (%s, replace=%b)%n", source, destination, format, replace);
        }).argument("source").argument("destination")
          .flag("replace", "Replace existing files")
          .option("format", "FORMAT", "Output format");

        parser.addCommand(copy);
        try {
            parser.parseOrThrow(args);
        } catch (UsageException error) {
            System.err.println(error.getMessage());
            System.err.println(parser.getApplicationName() + " " + copy.getUsage());
            System.exit(2);
        }
    }
}
```

Save the example as `Archive.java`. After `mvn clean verify`, try it with the Java source launcher.

```sh
java -cp target/arg-0.2.0.jar Archive.java copy "my file" output --replace --format zip
```

The example prints `my file -> output (zip, replace=true)`. It makes no filesystem changes.

## Input rules

- Use a single `ArgumentParser` for the application. Register commands with `addCommand`. A `CommandContainer` can hold commands and other containers. For example, put `copy` in a `files` container to accept `files copy …`.
- Declare required positional arguments in order. A declared flag such as `--replace` takes no value. An option such as `--format` consumes the next token. Values are strings. Applications own type conversion and validation.
- Flags and options can appear before, between or after positionals. Use `--` to end modifier parsing when an argument begins with two hyphens. A single hyphen or a negative number is an ordinary value. A token starting with `--` cannot be the value of an option.
- Arg binds the entire input before the callback runs. Unknown or repeated modifiers, missing values, missing arguments and extra arguments fail before execution. A new immutable `Arguments` object belongs to each invocation.
- `parseOrThrow` raises `UsageException` for invalid input without printing or invoking console handlers. The caller chooses the output stream and exit code. Callback failures propagate. Use `getCommands()`, `getUsage()` and `getHelpText()` to format help.

## Existing applications

The original `new Command(name, helpText)` subclass, `execute(List<CommandModifier>)` callback, `addCommandModifier` and `parse(String[])` entry point remain available. `parse` uses the registered exception handlers, including the built-in colored console handlers. The unknown-modifier handler now handles `CommandModifierNotFoundException`. Version 0.2.0 validates the complete modifier name and rejects duplicate input. Use `Command.of` for named positional access.

## Build and release

Run `mvn clean verify` with JDK 21. The tests cover the original callback, command containers, argument binding, independent invocations, error handling and command usage. The [release workflow](.github/workflows/maven-publish.yml) verifies pull requests and main. Publishing a GitHub release with a tag matching `v` followed by the Maven version runs verification and publishes the package.

[MIT license](LICENSE.md)
