package com.projectguard.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Dependency-free multi-page PDF 1.4 document builder for ProjectGuard Readiness Reports.
 * Produces valid binary application/pdf files using standard Type1 Helvetica fonts.
 */
public final class PdfReportBuilder {

    private PdfReportBuilder() {}

    public static byte[] buildPdf(String title, List<String> lines) {
        List<String> wrapped = new ArrayList<>();
        for (String line : lines) {
            if (line == null || line.isBlank()) {
                wrapped.add("");
                continue;
            }
            String clean = sanitizeAscii(line);
            int maxChars = 88;
            while (clean.length() > maxChars) {
                int split = clean.lastIndexOf(' ', maxChars);
                if (split <= 20) split = maxChars;
                wrapped.add(clean.substring(0, split));
                clean = "  " + clean.substring(split).trim();
            }
            wrapped.add(clean);
        }

        // Paginate ~44 lines per page
        List<List<String>> pages = new ArrayList<>();
        int linesPerPage = 44;
        for (int i = 0; i < wrapped.size(); i += linesPerPage) {
            pages.add(wrapped.subList(i, Math.min(wrapped.size(), i + linesPerPage)));
        }
        if (pages.isEmpty()) {
            pages.add(List.of(sanitizeAscii(title)));
        }

        // PDF Object numbering:
        // 1: Catalog, 2: Pages, 3: Font (Helvetica), 4: Bold Font (Helvetica-Bold)
        // Then per page: contentStreamObj, pageObj
        List<String> objects = new ArrayList<>();
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        int firstPageObjId = 5;
        StringBuilder kidsRef = new StringBuilder();
        for (int p = 0; p < pages.size(); p++) {
            int pageObjId = firstPageObjId + (p * 2) + 1;
            kidsRef.append(pageObjId).append(" 0 R ");
        }
        objects.add("2 0 obj\n<< /Type /Pages /Kids [ " + kidsRef + "] /Count " + pages.size() + " >>\nendobj\n");
        objects.add("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");
        objects.add("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");

        for (int p = 0; p < pages.size(); p++) {
            int contentObjId = firstPageObjId + (p * 2);
            int pageObjId = contentObjId + 1;
            StringBuilder stream = new StringBuilder();
            stream.append("BT\n");
            int y = 760;
            if (p == 0) {
                stream.append("/F2 15 Tf\n50 ").append(y).append(" Td\n(")
                        .append(escapePdf(sanitizeAscii(title))).append(") Tj\n");
                y -= 26;
            } else {
                stream.append("/F2 11 Tf\n50 ").append(y).append(" Td\n(")
                        .append(escapePdf(sanitizeAscii(title + " (Page " + (p + 1) + ")"))).append(") Tj\n");
                y -= 22;
            }
            stream.append("/F1 10 Tf\n");
            boolean firstTextOp = true;
            int prevY = y + (p == 0 ? 26 : 22);
            for (String line : pages.get(p)) {
                int dy = y - prevY;
                if (firstTextOp) {
                    stream.append("0 ").append(dy).append(" Td\n");
                    firstTextOp = false;
                } else {
                    stream.append("0 -15 Td\n");
                }
                if (line.startsWith("===") || line.startsWith("---")) {
                    stream.append("/F2 10 Tf (").append(escapePdf(line)).append(") Tj /F1 10 Tf\n");
                } else {
                    stream.append("(").append(escapePdf(line)).append(") Tj\n");
                }
                prevY = y;
                y -= 15;
            }
            stream.append("ET\n");
            String streamStr = stream.toString();
            objects.add(contentObjId + " 0 obj\n<< /Length " + streamStr.getBytes(StandardCharsets.US_ASCII).length
                    + " >>\nstream\n" + streamStr + "endstream\nendobj\n");
            objects.add(pageObjId + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] "
                    + "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + contentObjId + " 0 R >>\nendobj\n");
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] header = "%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII);
        out.writeBytes(header);

        List<Integer> offsets = new ArrayList<>();
        offsets.add(0); // obj 0
        for (String obj : objects) {
            offsets.add(out.size());
            out.writeBytes(obj.getBytes(StandardCharsets.US_ASCII));
        }

        int xrefPos = out.size();
        StringBuilder xref = new StringBuilder();
        xref.append("xref\n0 ").append(offsets.size()).append("\n");
        xref.append("0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) {
            xref.append(String.format("%010d 00000 n \n", offsets.get(i)));
        }
        xref.append("trailer\n<< /Size ").append(offsets.size()).append(" /Root 1 0 R >>\n");
        xref.append("startxref\n").append(xrefPos).append("\n%%EOF\n");
        out.writeBytes(xref.toString().getBytes(StandardCharsets.US_ASCII));
        return out.toByteArray();
    }

    private static String escapePdf(String s) {
        return s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private static String sanitizeAscii(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= 32 && c <= 126) sb.append(c);
            else if (c == '\u2192') sb.append("->");
            else if (c == '\u2014' || c == '\u2013') sb.append("-");
            else sb.append(' ');
        }
        return sb.toString();
    }
}

