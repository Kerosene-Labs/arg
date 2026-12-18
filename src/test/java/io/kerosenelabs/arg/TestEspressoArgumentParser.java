package io.kerosenelabs.arg;

import io.kerosenelabs.arg.exception.DuplicateCommandException;
import io.kerosenelabs.arg.exception.UsageException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TestEspressoArgumentParser {
    private static final ArgumentParser PARSER = new ArgumentParser("archive", "Manage files");
    private static final List<Arguments> calls = new ArrayList<>();
    private static final List<List<CommandModifier>> legacyCalls = new ArrayList<>();
    private static final CommandModifier verbose = new CommandModifier("verbose", "Print progress");

    @BeforeAll
    static void registerCommands() throws Exception {
        var copy = Command.of("copy", "Copy a file", calls::add)
                .argument("source").argument("destination")
                .flag("replace", "Replace existing files")
                .option("format", "FORMAT", "Output format");
        PARSER.addCommand(copy);
        var files = new CommandContainer("files", "File operations");
        var local = new CommandContainer("local", "Local storage");
        local.addCommand(copy);
        files.addChildCommandContainer(local);
        PARSER.addCommandContainer(files);
        var list = new Command("list", "List all files") {
            @Override
            public void execute(List<CommandModifier> modifiers) {
                legacyCalls.add(modifiers);
            }
        };
        list.addCommandModifier(verbose);
        PARSER.addCommand(list);
        PARSER.addCommand(Command.of("fail", "Report a failure", input -> {
            throw new IllegalStateException("application error");
        }));
    }

    @BeforeEach
    void resetCalls() {
        calls.clear();
        legacyCalls.clear();
    }

    @Test
    void parsesInterleavedOptionsAndPositionalsWithoutModifyingDeclarations() {
        PARSER.parseOrThrow("copy", "--format", "zip", "a file", "--replace", "out--1");
        PARSER.parseOrThrow("copy", "b", "c");
        assertEquals(2, calls.size());
        var first = calls.getFirst();
        assertEquals("a file", first.argument("source"));
        assertEquals("out--1", first.argument("destination"));
        assertTrue(first.has("replace"));
        assertTrue(first.value("replace").isEmpty());
        assertEquals("zip", first.value("format").orElseThrow());
        assertFalse(calls.getLast().has("replace"));
        assertTrue(calls.getLast().value("format").isEmpty());
        assertThrows(UnsupportedOperationException.class, first.positionals()::clear);
        assertThrows(UnsupportedOperationException.class, first.modifiers()::clear);
    }

    @Test
    void doubleDashPreservesLiteralFlagNamesEvenInNestedCommands() {
        PARSER.parseOrThrow("files", "local", "copy", "--format", "-1", "--", "--replace", "--");
        var input = calls.getFirst();
        assertEquals(Map.of("source", "--replace", "destination", "--"), input.positionals());
        assertEquals("-1", input.value("format").orElseThrow());
        assertFalse(input.has("replace"));
    }

    @Test
    void exposesTheRegisteredSyntaxWithoutChoosingAHelpFormat() {
        assertEquals("copy source destination [--replace] [--format FORMAT]", PARSER.getCommands().getFirst().getUsage());
        assertEquals("list [--verbose]", PARSER.getCommands().get(1).getUsage());
        assertThrows(UnsupportedOperationException.class, PARSER.getCommands()::clear);
    }

    @Test
    void originalCallbackAndModifierRegistrationStillWork() throws Exception {
        PARSER.parse(new String[]{"list", "--verbose"});
        PARSER.parseOrThrow("list");
        assertEquals(List.of(List.of(verbose), List.of()), legacyCalls);
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "files", "files local missing", "copy", "copy a", "copy a b c",
            "copy a b --unknown", "copy a b --format", "copy a b --format --replace",
            "copy a b --format zip --format tar", "copy --replace --replace a b", "list --nope"})
    void invalidInputNeverExecutesACallback(String command) {
        assertThrows(UsageException.class, () -> PARSER.parseOrThrow(command.split(" ")));
        assertTrue(calls.isEmpty());
        assertTrue(legacyCalls.isEmpty());
    }

    @Test
    void onlyLegacyModeCallsTheConsoleHandlers() throws Exception {
        var buffer = new ByteArrayOutputStream();
        var original = System.out;
        try (var console = new PrintStream(buffer)) {
            System.setOut(console);
            assertThrows(UsageException.class, PARSER::parseOrThrow);
            assertThrows(UsageException.class, () -> PARSER.parseOrThrow("list", "--unknown"));
            assertEquals(0, buffer.size());
            PARSER.parse(new String[]{"list", "--unknown"});
            assertTrue(buffer.toString().contains("--unknown"));
            buffer.reset();
            PARSER.parse(new String[]{"files"});
            assertTrue(buffer.toString().contains("files"));
            buffer.reset();
            PARSER.parse(new String[]{"copy"});
            assertTrue(buffer.toString().contains("source"));
        } finally {
            System.setOut(original);
        }
    }

    @Test
    void callbackFailureIsNotAnInputError() {
        var error = assertThrows(IllegalStateException.class, () -> PARSER.parseOrThrow("fail"));
        assertEquals("application error", error.getMessage());
    }

    @Test
    void rejectsDuplicateDeclarations() {
        var command = Command.of("list", "Test", calls::add).argument("name").flag("all", "All files");
        assertThrows(IllegalArgumentException.class, () -> command.argument("name"));
        assertThrows(IllegalArgumentException.class, () -> command.option("all", "n", "Limit"));
        assertThrows(DuplicateCommandException.class, () -> PARSER.addCommand(command));
    }
}
