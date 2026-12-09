package edu.nexusmind.pdf;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/papers")
public class PdfController {
    private final PdfService pdfs;

    public PdfController(PdfService pdfs) {
        this.pdfs = pdfs;
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<FileSystemResource> read(@PathVariable long id) {
        return pdfs.findPdf(id)
                .map(path -> ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_PDF)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=paper-" + id + ".pdf")
                        .header("X-Content-Type-Options", "nosniff")
                        .body(new FileSystemResource(path)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/demo.pdf")
    public ResponseEntity<byte[]> demo() throws IOException {
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            var page = new PDPage();
            document.addPage(page);
            try (var content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 20);
                content.newLineAtOffset(64, 700);
                content.showText("NexusMind PDF demonstration");
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(0, -32);
                content.showText("This page contains searchable text about graph theory.");
                content.newLineAtOffset(0, -20);
                content.showText("Search for graph theory, or try the literal value 25%.");
                for (int line = 0; line < 4; line++) {
                    content.newLineAtOffset(0, -24);
                    content.showText("Each uploaded paper keeps its original PDF and extracted text.");
                }
                content.newLineAtOffset(0, -32);
                content.showText("End of the demonstration. Final keyword: bibliography.");
                content.endText();
            }
            document.save(output);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=nexusmind-demo.pdf")
                    .body(output.toByteArray());
        }
    }
}
