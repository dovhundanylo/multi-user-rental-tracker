
package com;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.support.DbTestBase;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

public class MainTest extends DbTestBase {

    @Test
    void usesAppDbWithoutArguments() {
        assertEquals("jdbc:sqlite:app.db", Main.dbUrlFor(new String[0]));
    }

    @Test
    void usesTheFileGivenAsFirstArgument() {
        assertEquals("jdbc:sqlite:other.db", Main.dbUrlFor(new String[] {"other.db"}));
    }

    @Test
    void firstRunCreatesTheTablesAndTheAccountThenExitsCleanly() {
        String url = "jdbc:sqlite:" + new File(tempDir, "fresh.db").getAbsolutePath();
        var buffer = new ByteArrayOutputStream();

        Main.run(url, input("2", "liisa", "secret", "5"), new PrintStream(buffer, true, StandardCharsets.UTF_8));

        String output = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Goodbye!"));
        assertEquals("liisa", new com.repository.UserRepository(url).getUserById(1).getUsername());
    }

    @Test
    void aDatabaseThatCannotBeOpenedIsReportedAndTheAppStops() {
        var buffer = new ByteArrayOutputStream();

        Main.run("jdbc:sqlite:/Z:/fake_directory/app.db", input("5"),
                new PrintStream(buffer, true, StandardCharsets.UTF_8));

        String output = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.startsWith("Can't open the database."));
        assertTrue(!output.contains("Rental tracker"));
    }

    @Test
    void mainReadsTheKeyboardAndWritesToTheConsole() {
        InputStream realIn = System.in;
        PrintStream realOut = System.out;
        var buffer = new ByteArrayOutputStream();
        try {
            System.setIn(input("2", "liisa", "secret", "5"));
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));

            Main.main(new String[] {new File(tempDir, "main.db").getAbsolutePath()});
        } finally {
            System.setIn(realIn);
            System.setOut(realOut);
        }

        assertTrue(buffer.toString(StandardCharsets.UTF_8).contains("=== Rental tracker ==="));
    }

    @Test
    void testNullDbPath() {
        assertEquals("jdbc:sqlite:app.db", Main.dbUrlFor(new String[0], null));
    }

    @Test
    void testBlankDbPath() {
        assertEquals("jdbc:sqlite:app.db", Main.dbUrlFor(new String[0], " "));
    }

    @Test
    void testSomeDirectoryDbPath() {
        assertEquals("jdbc:sqlite:/app/data/app.db", Main.dbUrlFor(new String[0], "/app/data/app.db"));
    }

    @Test
    void testNullLogPath() {
        assertEquals("app.log", Main.logPath(null));
    }

    @Test
    void testBlankLogPath() {
        assertEquals("app.log", Main.logPath(" "));
    }

    @Test
    void testSomeDirectoryLogPath() {
        assertEquals("/app/data/app.log", Main.logPath("/app/data/app.log"));
    }

    private static InputStream input(String... lines) {
        return new ByteArrayInputStream((String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8));
    }
}