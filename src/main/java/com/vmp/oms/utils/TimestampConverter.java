package com.vmp.oms.utils;

import com.google.protobuf.Timestamp;

import java.time.Instant;

public class TimestampConverter {

    public static Timestamp toProtobufTimestamp(java.sql.Timestamp sqlTimestamp) {
        if (sqlTimestamp == null) {
            return null; // Or throw an IllegalArgumentException, depending on your null handling policy
        }

        // Recommended approach using Instant (Java 8+)
        Instant instant = sqlTimestamp.toInstant();
        return Timestamp.newBuilder()
                .setSeconds(instant.getEpochSecond())
                .setNanos(instant.getNano())
                .build();

        /*
         * Alternative using direct conversion from sqlTimestamp (less idiomatic for Java 8+)
         * This directly maps milliseconds and adds nanos.
         * Note: sqlTimestamp.getTime() gives milliseconds, so you need to convert it to seconds.
         * And sqlTimestamp.getNanos() gives the nanosecond part *after* the millisecond part.
         *
         * long milliseconds = sqlTimestamp.getTime();
         * long seconds = milliseconds / 1000;
         * int nanos = (int) (sqlTimestamp.getNanos()); // getNanos() already gives the fractional part
         *
         * // Handle potential negative nanos for timestamps before epoch, though less common with java.sql.Timestamp
         * // For java.sql.Timestamp, getTime() provides epoch milliseconds, and getNanos() is for the fractional part.
         *
         * return Timestamp.newBuilder()
         * .setSeconds(seconds)
         * .setNanos(nanos)
         * .build();
         */
    }
    /**
     * Converts a com.google.protobuf.Timestamp object to a java.sql.Timestamp object.
     * This method handles null input by returning null.
     *
     * @param protoTimestamp The com.google.protobuf.Timestamp to convert.
     * Can be null.
     * @return A java.sql.Timestamp equivalent, or null if the input was null.
     */
    public static java.sql.Timestamp toSqlTimestamp(Timestamp protoTimestamp) {
        if (protoTimestamp == null) {
            return null;
        }
        // com.google.protobuf.Timestamp stores seconds and nanos.
        // java.sql.Timestamp has a constructor that takes milliseconds.
        // The most robust way is to convert to java.time.Instant first.
        // Instant.ofEpochSecond(seconds, nanoAdjustments) is precise.
        Instant instant = Instant.ofEpochSecond(protoTimestamp.getSeconds(), protoTimestamp.getNanos());
        return java.sql.Timestamp.from(instant);

        /*
         * Alternative (less precise for nanos, but might be okay if nanos are not critical):
         * long milliseconds = protoTimestamp.getSeconds() * 1000 + protoTimestamp.getNanos() / 1_000_000;
         * return new java.sql.Timestamp(milliseconds);
         *
         * The Instant approach is generally preferred as it preserves nanosecond precision
         * and is part of the modern Java Date and Time API.
         */
    }
}
