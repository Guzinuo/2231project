package edu.nexusmind.pdf;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import edu.nexusmind.paper.PaperSummary;
import edu.nexusmind.paper.PaperRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pdf-test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class PdfModuleTest {
    @TempDir
    static Path storage;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("nexusmind.pdf.storage", () -> storage.toString());
    }

    @Autowired PdfService pdfs;
    @Autowired PaperRepository papers;
    @Autowired MockMvc mvc;

    @Test
    void uploadsSearchablePdfAndServesItInlineWithRangeSupport() throws Exception {
        byte[] demo = mvc.perform(get("/api/papers/demo.pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();

        var paper = pdfs.upload("C:\\fakepath\\sample.PDF", new ByteArrayInputStream(demo));
        assertThat(paper.getTitle()).isEqualTo("sample");
        assertThat(papers.findById(paper.getId()).orElseThrow().getExtractedText())
                .contains("graph theory", "25%");
        assertThat(pdfs.findPdf(paper.getId()).orElseThrow()).hasParent(storage);
        assertThat(Files.readAllBytes(storage.resolve(paper.getStorageKey()))).isEqualTo(demo);
        assertThat(pdfs.listPapers()).extracting(PaperSummary::id).contains(paper.getId());
        assertThat(pdfs.search(" GRAPH THEORY ")).extracting(PaperSummary::id).containsExactly(paper.getId());
        assertThat(pdfs.search("25%")).extracting(PaperSummary::id).containsExactly(paper.getId());
        assertThat(pdfs.search("bibliography")).extracting(PaperSummary::id).containsExactly(paper.getId());
        assertThat(pdfs.search("_")).isEmpty();
        assertThat(pdfs.search("missing phrase")).isEmpty();

        mvc.perform(get("/api/papers/{id}/pdf", paper.getId()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=paper-" + paper.getId() + ".pdf"))
                .andExpect(content().bytes(demo));
        mvc.perform(get("/api/papers/{id}/pdf", paper.getId()).header(HttpHeaders.RANGE, "bytes=0-4"))
                .andExpect(status().isPartialContent())
                .andExpect(content().string("%PDF-"));
        mvc.perform(get("/api/papers/{id}/pdf", Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidUploadsWithoutPersistingAnything() throws Exception {
        long baseline = papers.count();
        long fileCount;
        try (var files = Files.list(storage)) {
            fileCount = files.count();
        }
        assertThatThrownBy(() -> pdfs.upload("fake.txt", bytes("%PDF-")))
                .isInstanceOf(PdfService.InvalidPdfException.class).hasMessageContaining(".pdf");
        assertThatThrownBy(() -> pdfs.upload("fake.pdf", bytes("plain text")))
                .isInstanceOf(PdfService.InvalidPdfException.class).hasMessageContaining("有效");
        assertThatThrownBy(() -> pdfs.upload("broken.pdf", bytes("%PDF-1.7\n")))
                .isInstanceOf(PdfService.InvalidPdfException.class).hasMessageContaining("损坏");
        assertThatThrownBy(() -> pdfs.upload("large.pdf",
                new ByteArrayInputStream(new byte[PdfService.MAX_UPLOAD_BYTES + 1])))
                .isInstanceOf(PdfService.InvalidPdfException.class).hasMessageContaining("10 MiB");
        assertThat(papers.count()).isEqualTo(baseline);
        try (var files = Files.list(storage)) {
            assertThat(files.count()).isEqualTo(fileCount);
        }
    }

    private static ByteArrayInputStream bytes(String value) {
        return new ByteArrayInputStream(value.getBytes(StandardCharsets.US_ASCII));
    }
}
