package org.mifos.cashflow;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BuildConstraintsTest {

    private static final Pattern JAVAX = Pattern.compile("^import\\s+javax\\.(servlet|persistence|validation|annotation)\\b.*");
    private static final Pattern LEGACY = Pattern.compile("^import\\s+(static\\s+)?org\\.mifos\\.(platform|dto|clientportfolio)\\b.*");

    @Test @DisplayName("TC-CF-098 no javax imports and no legacy mifos imports")
    void tc098() throws IOException {
        List<String> javax = new ArrayList<>();
        List<String> legacy = new ArrayList<>();
        for (String root : new String[] {"src/main", "src/test"}) {
            try (Stream<Path> files = Files.walk(Path.of(root))) {
                for (Path p : files.filter(f -> f.toString().endsWith(".java"))
                        .filter(f -> !f.getFileName().toString().equals("BuildConstraintsTest.java")).toList()) {
                    for (String line : Files.readAllLines(p)) {
                        if (JAVAX.matcher(line.trim()).matches()) {
                            javax.add(p + ": " + line);
                        }
                        if (LEGACY.matcher(line.trim()).matches()) {
                            legacy.add(p + ": " + line);
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), javax);
        assertEquals(List.of(), legacy);
    }
}
