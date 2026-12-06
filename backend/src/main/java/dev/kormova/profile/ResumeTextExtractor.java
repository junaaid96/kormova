package dev.kormova.profile;

import dev.kormova.common.ApiException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Pulls plain text out of uploaded resumes (PDF via Apache PDFBox, or plain text/Markdown). */
@Component
public class ResumeTextExtractor {
    public static final Map<String, String> SUPPORTED = Map.of(
            "application/pdf", "pdf", "text/plain", "txt", "text/markdown", "md");

    public String extension(String contentType, String fileName) {
        var ext = SUPPORTED.get(contentType == null ? "" : contentType.toLowerCase());
        if (ext == null && fileName != null) {
            var lower = fileName.toLowerCase();
            if (lower.endsWith(".pdf")) ext = "pdf";
            else if (lower.endsWith(".txt")) ext = "txt";
            else if (lower.endsWith(".md")) ext = "md";
        }
        if (ext == null) throw ApiException.badRequest("Upload a PDF or plain-text resume");
        return ext;
    }

    public String extract(byte[] bytes, String extension) {
        if (!"pdf".equals(extension)) return clean(new String(bytes, StandardCharsets.UTF_8));
        if (bytes.length < 5 || !new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) {
            throw ApiException.badRequest("This file is not a valid PDF");
        }
        try (var doc = Loader.loadPDF(bytes)) {
            if (doc.isEncrypted()) throw ApiException.badRequest("Password-protected PDFs are not supported");
            var stripper = new PDFTextStripper();
            stripper.setEndPage(6);
            return clean(stripper.getText(doc));
        } catch (IOException e) {
            throw ApiException.badRequest("Could not read this PDF");
        }
    }

    private static String clean(String text) {
        var t = text.replace("\r", "").replaceAll("[ \\t\\x0B\\f]+", " ").replaceAll("\\n{3,}", "\n\n").trim();
        return t.length() > 20000 ? t.substring(0, 20000) : t;
    }
}
