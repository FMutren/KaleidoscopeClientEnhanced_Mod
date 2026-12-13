package ict.minesunshineone.kaleido.enhanced.wire;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;

/** Standalone Java 21 config checks; never touches the game directory. */
public final class EnhancedConfigContract {
    private EnhancedConfigContract() { }

    public static void main(String[] args) {
        run();
        System.out.println("EnhancedConfigContract: ALL PASSED");
    }

    public static void run() {
        testJson();
        try {
            Path root = Files.createTempDirectory("enhanced-config-");
            try {
                testFiles(root.resolve("config").resolve(EnhancedConfigData.FILE_NAME));
            } finally {
                try (var paths = Files.walk(root)) {
                    for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                        Files.delete(path);
                    }
                }
            }
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static void testJson() {
        check(EnhancedConfigData.fromJson(" \r\n{ \t } ").blockHudEnabled, "Empty object defaults");
        EnhancedConfigData parsed = EnhancedConfigData.fromJson("""
                { "blockHudEnabled": false, "blockHudOffsetX": -999,
                  "tipsyRollMultiplier": 1.25E+0, "tipsyVignetteStrength": 5e-1 }
                """);
        check(!parsed.blockHudEnabled && parsed.blockHudOffsetX == -400, "Flags and offset clamp");
        check(parsed.tipsyRollMultiplier == 1.25f && parsed.tipsyVignetteStrength == 0.5f, "Exponents");
        check(parsed.toJson().equals(EnhancedConfigData.fromJson(parsed.toJson()).toJson()), "Round trip");

        for (String json : new String[] {
                null, "", "[]", "{}{}", "\f{}", "{garbage}", "{,\"a\":true}", "{\"a\":true, }",
                "{\"a\":true \"b\":false}", "{\"a\":false,,\"b\":true}", "{\"a\":true/*comment*/}",
                "{\"a\":true,\"a\":false}", "{\"a\":{\"blockHudEnabled\":false}}", "{\"a\":[1]}",
                "{\"blockHudEnabled\":false", "{\"blockHudEnabled\":false,\"blockHudOffsetY\":}",
                "{\"blockHudEnabled\":falsex}", "{\"blockHudEnabled\":1}", "{\"blockHudEnabled\":\"false\"}",
                "{\"blockHudOffsetX\":true}", "{\"blockHudOffsetX\":1.5}", "{\"blockHudOffsetX\":2147483648}"
        }) {
            reject(json);
        }
        for (String token : List.of("null", "false", "NaN", "Infinity", "+2", "01", "-01", ".5", "1.", "1e", "1e+", "1e999")) {
            reject("{\"tipsyRollMultiplier\":" + token + "}");
        }
    }

    private static void reject(String json) {
        try {
            EnhancedConfigData.fromJson(json);
            throw new AssertionError("Accepted invalid config: " + json);
        } catch (IllegalArgumentException expected) {
            // Invalid entries must reject the entire document.
        }
    }

    private static void testFiles(Path file) throws IOException {
        List<Throwable> warnings = new ArrayList<>();
        BiConsumer<String, Throwable> warn = (message, error) -> warnings.add(error);
        check(EnhancedConfigData.reloadIfPresent(file, warn) == null && Files.notExists(file), "No creation on reload");
        EnhancedConfigData initial = EnhancedConfigData.loadOrCreate(file, warn);
        check(Files.readString(file).equals(initial.toJson()) && warnings.isEmpty(), "First run creates defaults");

        String edited = "{ \"futureOption\": 42, \"blockHudEnabled\": false, \"blockHudOffsetY\": 999 }\r\n";
        Files.writeString(file, edited);
        EnhancedConfigData loaded = EnhancedConfigData.loadOrCreate(file, warn);
        check(!loaded.blockHudEnabled && loaded.blockHudOffsetY == 300, "Load and clamp in memory");
        check(!EnhancedConfigData.reloadIfPresent(file, warn).blockHudEnabled, "Apply valid edit");
        check(Files.readString(file).equals(edited) && warnings.isEmpty(), "Preserve formatting and unknown keys");

        for (byte[] invalid : List.of(
                "{\"blockHudEnabled\":false,}".getBytes(StandardCharsets.UTF_8),
                new byte[] {'{', (byte) 0xFF, '}'},
                ("{}" + " ".repeat(65536)).getBytes(StandardCharsets.UTF_8))) {
            Files.write(file, invalid);
            check(EnhancedConfigData.loadOrCreate(file, warn).blockHudEnabled, "Startup fallback");
            check(EnhancedConfigData.reloadIfPresent(file, warn) == null, "Reject invalid reload");
            check(warnings.size() == 2 && Arrays.equals(Files.readAllBytes(file), invalid), "Warn without rewriting");
            warnings.clear();
        }

        Files.writeString(file, edited);
        loaded.blockHudEnabled = true;
        loaded.tipsyRollMultiplier = Float.NaN;
        loaded.tipsyVignetteStrength = Float.POSITIVE_INFINITY;
        try (var previous = Files.newInputStream(file)) {
            loaded.save(file, warn);
            check(edited.equals(new String(previous.readAllBytes(), StandardCharsets.UTF_8)), "Replace, never truncate in place");
        }
        // Windows can deny replacement while a reader has the file open.
        if (!warnings.isEmpty()) {
            check(warnings.size() == 1 && Files.readString(file).equals(edited), "Locked file must stay intact");
            warnings.clear();
            loaded.save(file, warn);
        }
        check(Float.isNaN(loaded.tipsyRollMultiplier), "Saving must not mutate the active config");
        EnhancedConfigData saved = EnhancedConfigData.reloadIfPresent(file, warn);
        check(warnings.isEmpty() && saved != null && saved.blockHudEnabled && saved.tipsyRollMultiplier == 1.0f
                && saved.tipsyVignetteStrength == 1.0f, "Save valid JSON and recover after failed reload");

        Files.delete(file);
        Files.createDirectory(file);
        Path marker = Files.writeString(file.resolve("marker"), "keep");
        loaded.save(file, warn);
        check(warnings.size() == 1 && Files.readString(marker).equals("keep"), "Failed replacement preserves destination");
        try (var entries = Files.list(file.getParent())) {
            check(entries.toList().equals(List.of(file)), "Clean up temporary files after success and failure");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
