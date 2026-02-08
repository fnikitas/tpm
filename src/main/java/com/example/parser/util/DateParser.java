package com.example.parser.util;

// Утилита безопасного парсинга дат из разных форматов.
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;

public final class DateParser {

    private DateParser() {
    }

    public static Optional<LocalDateTime> parseDateTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String value = raw.trim();

        try {
            return Optional.of(OffsetDateTime.parse(value).toLocalDateTime());
        } catch (DateTimeParseException ignored) {
        }

        try {
            return Optional.of(ZonedDateTime.parse(value).toLocalDateTime());
        } catch (DateTimeParseException ignored) {
        }

        try {
            return Optional.of(LocalDateTime.parse(value));
        } catch (DateTimeParseException ignored) {
        }

        try {
            return Optional.of(Instant.parse(value).atOffset(ZoneOffset.UTC).toLocalDateTime());
        } catch (DateTimeParseException ignored) {
        }

        try {
            return Optional.of(LocalDate.parse(value).atStartOfDay());
        } catch (DateTimeParseException ignored) {
        }

        return Optional.empty();
    }
}
