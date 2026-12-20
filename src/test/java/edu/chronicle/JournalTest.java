package edu.chronicle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JournalTest {
    @TempDir Path directory;
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);

    @Test void addPreservesPreviousEntriesAndUtf8() throws Exception {
        Path file = directory.resolve("journal.txt");
        Journal journal = new Journal(file, clock);
        journal.add("Первая запись");
        journal.add("Вторая запись");
        assertEquals(List.of("[2026-01-02T03:04:05Z] Первая запись",
                "[2026-01-02T03:04:05Z] Вторая запись"), Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    @Test void listIncludesFirstLineAndKeepsOrder() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.write(file, List.of("first", "second"), StandardCharsets.UTF_8);
        assertEquals(List.of("first", "second"), new Journal(file, clock).list());
    }

    @Test void absentJournalIsEmpty() throws Exception {
        assertTrue(new Journal(directory.resolve("missing.txt"), clock).list().isEmpty());
    }

    @Test void rejectsBlankAndMultilineEntriesWithoutChangingFile() throws Exception {
        Path file = directory.resolve("journal.txt");
        Journal journal = new Journal(file, clock);
        journal.add("original");
        byte[] before = Files.readAllBytes(file);
        for (String invalid : List.of("", "  ", "one\ntwo", "one\rtwo")) {
            assertThrows(IllegalArgumentException.class, () -> journal.add(invalid));
        }
        assertArrayEquals(before, Files.readAllBytes(file));
    }

    @Test void ioErrorIsReportedToCaller() throws Exception {
        Journal journal = new Journal(directory.resolve("absent-parent").resolve("journal.txt"), clock);
        assertThrows(java.io.IOException.class, () -> journal.add("text"));
    }

    @Test void listWithLimitReturnsLastNEntries() throws Exception {
        Path file = directory.resolve("journal.txt");
        List<String> allLines = List.of(
                "[2026-01-01T00:00:00Z] First",
                "[2026-01-01T00:01:00Z] Second",
                "[2026-01-01T00:02:00Z] Third",
                "[2026-01-01T00:03:00Z] Fourth",
                "[2026-01-01T00:04:00Z] Fifth"
        );
        Files.write(file, allLines, StandardCharsets.UTF_8);

        Journal journal = new Journal(file, clock);

        List<String> limited = journal.list(2);
        assertEquals(2, limited.size());
        assertEquals("[2026-01-01T00:03:00Z] Fourth", limited.get(0));
        assertEquals("[2026-01-01T00:04:00Z] Fifth", limited.get(1));
    }

    @Test void listWithLimitGreaterThanSizeReturnsAllEntries() throws Exception {
        Path file = directory.resolve("journal.txt");
        List<String> allLines = List.of("[2026-01-01T00:00:00Z] OnlyOne");
        Files.write(file, allLines, StandardCharsets.UTF_8);

        Journal journal = new Journal(file, clock);

        List<String> limited = journal.list(10);
        assertEquals(1, limited.size());
        assertEquals("[2026-01-01T00:00:00Z] OnlyOne", limited.get(0));
    }

    @Test void listWithLimitOnEmptyJournalReturnsEmptyList() throws Exception {
        Path file = directory.resolve("journal.txt");
        Journal journal = new Journal(file, clock);

        List<String> limited = journal.list(5);
        assertTrue(limited.isEmpty());
    }

    @Test void listWithLimitZeroOrNegativeIsHandledByLogic() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.write(file, List.of("[2026-01-01T00:00:00Z] Entry"), StandardCharsets.UTF_8);
        Journal journal = new Journal(file, clock);

        assertTrue(journal.list(0).isEmpty());
    }
}
