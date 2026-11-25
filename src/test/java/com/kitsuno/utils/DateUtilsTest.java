package com.kitsuno.utils;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;

class DateUtilsTest {

    private static final DateTimeFormatter EXPECTED_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    @Test
    void testFormatTimestampUsesDayMonthYearAndA24HourClock() {
        long timestamp = Instant.parse("2024-06-15T12:00:00Z").toEpochMilli();

        String result = DateUtils.formatTimestamp(timestamp);

        assertThat(result).matches("\\d{2}-\\d{2}-\\d{4} \\d{2}:\\d{2}:\\d{2}");
        assertThat(result).isEqualTo(EXPECTED_FORMAT.format(Instant.ofEpochMilli(timestamp)));
    }

    @Test
    void testFormatTimestampIgnoresMilliseconds() {
        long timestamp = Instant.parse("2024-06-15T12:00:00Z").toEpochMilli();

        assertThat(DateUtils.formatTimestamp(timestamp + 999)).isEqualTo(DateUtils.formatTimestamp(timestamp));
        assertThat(DateUtils.formatTimestamp(timestamp + 1000)).isNotEqualTo(DateUtils.formatTimestamp(timestamp));
    }
}