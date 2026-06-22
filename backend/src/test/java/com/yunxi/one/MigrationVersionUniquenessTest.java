package com.yunxi.one;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MigrationVersionUniquenessTest {

    private static final Pattern VERSION = Pattern.compile("^V([^_]+)__.+\\.sql$");

    @Test
    void flywayMigrationVersionsAreUnique() throws IOException {
        Path directory = Path.of("src", "main", "resources", "sql", "migrations");
        Map<String, List<String>> filesByVersion;
        try (var files = Files.list(directory)) {
            filesByVersion = files.map(path -> path.getFileName().toString())
                    .map(VERSION::matcher)
                    .filter(Matcher::matches)
                    .collect(Collectors.groupingBy(matcher -> matcher.group(1),
                            Collectors.mapping(Matcher::group, Collectors.toList())));
        }
        List<List<String>> duplicates = filesByVersion.values().stream()
                .filter(files -> files.size() > 1)
                .toList();
        assertTrue(duplicates.isEmpty(), "Flyway migration versions must be unique: " + duplicates);
    }
}
