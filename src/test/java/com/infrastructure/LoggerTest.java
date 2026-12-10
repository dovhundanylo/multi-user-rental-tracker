package com.infrastructure;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class LoggerTest {
    @TempDir 
    File tempLg;

    Logger loggerTest;
    private String lgUrl;

    @BeforeEach 
    void initLg() {
        File testLg = new File(tempLg, "test.log");
        lgUrl = testLg.getAbsolutePath();
        loggerTest = new Logger(lgUrl);
    }

    @Test 
    void testDefaultConstructor() {
        Logger logger = new Logger();
        assertNotNull(logger);
    }

    @Test 
    void testLogEntry() throws IOException {
        String del = " | ";
        Map<String, Object> fields1 = new LinkedHashMap<>();
        fields1.put("op", "value");
        fields1.put("error", 404);
        loggerTest.info("info.event", fields1);
        Map<String, Object> fields2 = new LinkedHashMap<>();
        fields2.put("password", "value");
        fields2.put("error", "idk");
        loggerTest.warn("warn.event", fields2);
        Map<String, ?> fields3 = Map.of();
        loggerTest.error("error.event", fields3);
        loggerTest.info("info.event", null);
        Map<String, Object> fields4 = new LinkedHashMap<>();
        fields4.put(null, 95);
        loggerTest.info("info.event", fields4);
        List<String> lines = Files.readAllLines(Path.of(lgUrl));
        String line[] = lines.get(0).split(" \\| ");
        assertTrue(line[0].matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z"));
        assertTrue(lines.get(0).endsWith("INFO " + del + "info.event" + del + "op=value error=404"));
        assertTrue(lines.get(1).endsWith("WARN " + del + "warn.event" + del + "error=idk"));
        assertTrue(lines.get(2).endsWith("ERROR" + del + "error.event" + del + ""));
        assertTrue(lines.get(3).endsWith("INFO " + del + "info.event" + del));
        assertTrue(lines.get(4).endsWith("INFO " + del + "info.event" + del));
    }

    @Test 
    void testParentDirectory() throws IOException {
        Logger logger = new Logger("temp.log");
        logger.info("info.test", null);
        Files.deleteIfExists(Path.of("temp.log"));
    }

    @Test 
    void testWrongPath() {
        Logger logger = new Logger(tempLg.getAbsolutePath());
        assertDoesNotThrow(() -> logger.info("info.test", null));
    }
}
