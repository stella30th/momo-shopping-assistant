package com.momoassistant.ingestion.csv;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Minimal RFC 4180 CSV reader with encoding and delimiter detection. Pure, no dependencies. */
public final class CsvReader {

    private CsvReader() {}

    public static final char[] DELIMITERS = {',', ';', '\t', '|'};

    /** UTF-8 (with or without BOM) first; falls back to Windows-1258 (Vietnamese), then Windows-1252. */
    public static String decode(byte[] bytes) {
        int offset = bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF ? 3 : 0;
        ByteBuffer buf = ByteBuffer.wrap(bytes, offset, bytes.length - offset);
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(buf).toString();
        } catch (CharacterCodingException e) {
            Charset fallback = Charset.isSupported("windows-1258") ? Charset.forName("windows-1258") : Charset.forName("windows-1252");
            return new String(bytes, offset, bytes.length - offset, fallback);
        }
    }

    /** Picks the delimiter that splits the first non-empty lines into the most consistent column count. */
    public static char detectDelimiter(String text) {
        String[] lines = text.split("\\R", 30);
        char best = ',';
        int bestScore = -1;
        for (char d : DELIMITERS) {
            int max = 0;
            for (String line : lines) {
                if (line.isBlank()) {
                    continue;
                }
                max = Math.max(max, parseLine(line, d).size());
            }
            if (max > bestScore) {
                bestScore = max;
                best = d;
            }
        }
        return best;
    }

    public static List<List<String>> parse(String text, char delimiter) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cell.append(c);
                }
            } else if (c == '"' && cell.isEmpty()) {
                quoted = true;
            } else if (c == delimiter) {
                row.add(cell.toString().trim());
                cell.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(cell.toString().trim());
                cell.setLength(0);
                addRow(rows, row);
                row = new ArrayList<>();
            } else {
                cell.append(c);
            }
            i++;
        }
        if (!cell.isEmpty() || !row.isEmpty()) {
            row.add(cell.toString().trim());
            addRow(rows, row);
        }
        return rows;
    }

    private static void addRow(List<List<String>> rows, List<String> row) {
        if (row.stream().anyMatch(s -> !s.isEmpty())) {
            rows.add(row);
        }
    }

    private static List<String> parseLine(String line, char delimiter) {
        List<List<String>> parsed = parse(line, delimiter);
        return parsed.isEmpty() ? List.of() : parsed.getFirst();
    }
}
