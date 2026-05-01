package proofvault.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PdfReportService {
    private static final int MAX_LINES_PER_PAGE = 42;

    public void writeReport(Path destination, List<String> lines) throws IOException {
        Files.createDirectories(destination.getParent());

        List<List<String>> pages = paginate(lines);
        List<byte[]> objects = new ArrayList<>();

        objects.add("""
                << /Type /Catalog /Pages 2 0 R >>
                """.getBytes(StandardCharsets.US_ASCII));

        StringBuilder kids = new StringBuilder();
        for (int index = 0; index < pages.size(); index++) {
            int pageObjectNumber = 3 + (index * 2);
            kids.append(pageObjectNumber).append(" 0 R ");
        }
        objects.add(("""
                << /Type /Pages /Kids [ %s] /Count %d >>
                """.formatted(kids, pages.size())).getBytes(StandardCharsets.US_ASCII));

        for (List<String> pageLines : pages) {
            int contentObjectNumber = objects.size() + 2;
            objects.add(("""
                    << /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792]
                    /Resources << /Font << /F1 << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> >> >>
                    /Contents %d 0 R >>
                    """.formatted(contentObjectNumber)).getBytes(StandardCharsets.US_ASCII));

            StringBuilder content = new StringBuilder();
            content.append("BT\n/F1 11 Tf\n50 760 Td\n14 TL\n");
            boolean firstLine = true;
            for (String line : pageLines) {
                if (!firstLine) {
                    content.append("T*\n");
                }
                content.append("(").append(escape(line)).append(") Tj\n");
                firstLine = false;
            }
            content.append("ET\n");

            byte[] streamBytes = content.toString().getBytes(StandardCharsets.US_ASCII);
            String object = "<< /Length %d >>\nstream\n%s\nendstream".formatted(streamBytes.length,
                    new String(streamBytes, StandardCharsets.US_ASCII));
            objects.add(object.getBytes(StandardCharsets.US_ASCII));
        }

        byte[] pdfBytes = assemblePdf(objects);
        Files.write(destination, pdfBytes);
    }

    private List<List<String>> paginate(List<String> lines) {
        List<List<String>> pages = new ArrayList<>();
        List<String> currentPage = new ArrayList<>();
        for (String line : lines) {
            if (currentPage.size() == MAX_LINES_PER_PAGE) {
                pages.add(currentPage);
                currentPage = new ArrayList<>();
            }
            currentPage.add(trimLine(line));
        }
        if (currentPage.isEmpty()) {
            currentPage.add("");
        }
        pages.add(currentPage);
        return pages;
    }

    private String trimLine(String line) {
        if (line == null) {
            return "";
        }
        if (line.length() <= 95) {
            return line;
        }
        return line.substring(0, 92) + "...";
    }

    private String escape(String line) {
        return line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private byte[] assemblePdf(List<byte[]> objects) {
        StringBuilder builder = new StringBuilder("%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);

        for (int index = 0; index < objects.size(); index++) {
            offsets.add(builder.toString().getBytes(StandardCharsets.US_ASCII).length);
            builder.append(index + 1).append(" 0 obj\n");
            builder.append(new String(objects.get(index), StandardCharsets.US_ASCII));
            if (!builder.toString().endsWith("\n")) {
                builder.append('\n');
            }
            builder.append("endobj\n");
        }

        int xrefPosition = builder.toString().getBytes(StandardCharsets.US_ASCII).length;
        builder.append("xref\n");
        builder.append("0 ").append(objects.size() + 1).append("\n");
        builder.append("0000000000 65535 f \n");
        for (int index = 1; index < offsets.size(); index++) {
            builder.append(String.format("%010d 00000 n %n", offsets.get(index)));
        }
        builder.append("trailer\n");
        builder.append("<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\n");
        builder.append("startxref\n");
        builder.append(xrefPosition).append("\n");
        builder.append("%%EOF");
        return builder.toString().getBytes(StandardCharsets.US_ASCII);
    }
}
