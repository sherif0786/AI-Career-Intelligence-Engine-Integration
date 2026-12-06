package com.aijobscreening.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.InflaterInputStream;

/**
 * Pure Java PDF Text Extraction Utility.
 * Extracts text from PDF documents without external framework dependencies.
 */
public class PdfUtil {

    private static final Pattern STREAM_PATTERN = Pattern.compile("stream[\\r\\n]+(.*?)endstream", Pattern.DOTALL);
    private static final Pattern TJ_PATTERN = Pattern.compile("\\((.*?)\\)\\s*Tj", Pattern.DOTALL);
    private static final Pattern TJ_ARRAY_PATTERN = Pattern.compile("\\[(.*?)\\]\\s*TJ", Pattern.DOTALL);
    private static final Pattern STRING_IN_ARRAY = Pattern.compile("\\((.*?)\\)", Pattern.DOTALL);

    public static String extractText(File file) {
        if (file == null || !file.exists()) return "";
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] bytes = fis.readAllBytes();
            return extractText(bytes);
        } catch (Exception e) {
            System.err.println("[PdfUtil] Failed to read PDF file: " + e.getMessage());
            return "";
        }
    }

    public static String extractText(byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length == 0) return "";
        StringBuilder textBuilder = new StringBuilder();

        // 1. Scan for stream blocks in the PDF
        String pdfRaw = new String(pdfBytes, StandardCharsets.ISO_8859_1);
        int streamIndex = 0;

        while ((streamIndex = pdfRaw.indexOf("stream", streamIndex)) != -1) {
            int streamStart = streamIndex + 6;
            if (streamStart < pdfRaw.length() && pdfRaw.charAt(streamStart) == '\r') streamStart++;
            if (streamStart < pdfRaw.length() && pdfRaw.charAt(streamStart) == '\n') streamStart++;

            int streamEnd = pdfRaw.indexOf("endstream", streamStart);
            if (streamEnd == -1) break;

            int len = streamEnd - streamStart;
            if (len > 0 && streamStart + len <= pdfBytes.length) {
                byte[] streamBytes = new byte[len];
                System.arraycopy(pdfBytes, streamStart, streamBytes, 0, len);

                // Attempt Flate decompression
                String content = null;
                try (ByteArrayInputStream bais = new ByteArrayInputStream(streamBytes);
                     InflaterInputStream iis = new InflaterInputStream(bais);
                     ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[1024];
                    int r;
                    while ((r = iis.read(buffer)) != -1) {
                        baos.write(buffer, 0, r);
                    }
                    content = baos.toString(StandardCharsets.ISO_8859_1);
                } catch (Exception ignored) {
                    // Stream was not Flate-compressed; treat as raw
                    content = new String(streamBytes, StandardCharsets.ISO_8859_1);
                }

                if (content != null) {
                    extractTextFromContent(content, textBuilder);
                }
            }
            streamIndex = streamEnd + 9;
        }

        String result = textBuilder.toString().trim();
        // If structured text extraction yielded minimal text, run heuristic extraction
        if (result.length() < 30) {
            result = extractPrintableTextFallback(pdfRaw);
        }

        return cleanExtractedText(result);
    }

    private static void extractTextFromContent(String content, StringBuilder sb) {
        // Look for (Text) Tj operators
        Matcher m1 = TJ_PATTERN.matcher(content);
        while (m1.find()) {
            sb.append(cleanPdfString(m1.group(1))).append(" ");
        }

        // Look for [(Text) -20 (More Text)] TJ operators
        Matcher m2 = TJ_ARRAY_PATTERN.matcher(content);
        while (m2.find()) {
            String arrayContent = m2.group(1);
            Matcher sub = STRING_IN_ARRAY.matcher(arrayContent);
            while (sub.find()) {
                sb.append(cleanPdfString(sub.group(1)));
            }
            sb.append(" ");
        }
    }

    private static String extractPrintableTextFallback(String raw) {
        StringBuilder sb = new StringBuilder();
        StringBuilder word = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if ((c >= 32 && c <= 126) || c == '\n' || c == '\r' || c == '\t') {
                word.append(c);
            } else {
                if (word.length() >= 4) {
                    sb.append(word).append(" ");
                }
                word.setLength(0);
            }
        }
        if (word.length() >= 4) {
            sb.append(word);
        }
        return sb.toString();
    }

    private static String cleanPdfString(String s) {
        return s.replace("\\(", "(")
                .replace("\\)", ")")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t");
    }

    private static String cleanExtractedText(String text) {
        return text.replaceAll("[\\t ]+", " ")
                   .replaceAll("(\\r?\\n){3,}", "\n\n")
                   .trim();
    }
}
