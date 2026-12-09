package edu.nexusmind.pdf;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import edu.nexusmind.paper.Paper;
import edu.nexusmind.paper.PaperRepository;
import edu.nexusmind.paper.PaperSummary;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PdfService {
    public static final int MAX_UPLOAD_BYTES = 10 * 1024 * 1024;
    private static final byte[] PDF_HEADER = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final PaperRepository papers;
    private final Path storage;
    private final TransactionTemplate transactions;

    public PdfService(PaperRepository papers, @Value("${nexusmind.pdf.storage}") String storage,
                      PlatformTransactionManager transactionManager) {
        this.papers = papers;
        this.storage = Path.of(storage).toAbsolutePath().normalize();
        transactions = new TransactionTemplate(transactionManager);
        transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public Paper upload(String fileName, InputStream input) throws IOException {
        String name = fileName == null ? "" : fileName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).strip();
        if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf") || name.length() <= 4 || name.length() > 255) {
            throw new InvalidPdfException("请选择文件名有效的 .pdf 文件。");
        }

        byte[] content = input.readNBytes(MAX_UPLOAD_BYTES + 1);
        if (content.length > MAX_UPLOAD_BYTES) {
            throw new InvalidPdfException("PDF 大小不能超过 10 MiB。");
        }
        if (!Arrays.equals(content, 0, Math.min(content.length, PDF_HEADER.length),
                PDF_HEADER, 0, PDF_HEADER.length)) {
            throw new InvalidPdfException("文件内容不是有效的 PDF。");
        }

        String extractedText = extract(content);
        String key = UUID.randomUUID() + ".pdf";
        Files.createDirectories(storage);
        Path pending = Files.createTempFile(storage, "upload-", ".tmp");
        Path destination = storage.resolve(key);
        boolean moved = false;
        try {
            Files.write(pending, content);
            Files.move(pending, destination);
            moved = true;
            Paper paper = new Paper(name.substring(0, name.length() - 4), key, extractedText, Instant.now());
            return transactions.execute(status -> papers.save(paper));
        } catch (IOException | RuntimeException failure) {
            try {
                Files.deleteIfExists(moved ? destination : pending);
            } catch (IOException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
    }

    private String extract(byte[] content) {
        try (var document = Loader.loadPDF(content)) {
            if (document.isEncrypted()) {
                throw new InvalidPdfException("请上传未加密的 PDF。");
            }
            if (document.getNumberOfPages() == 0) {
                throw new InvalidPdfException("PDF 至少需要包含一页。");
            }
            return new PDFTextStripper().getText(document);
        } catch (InvalidPasswordException e) {
            throw new InvalidPdfException("请上传未加密的 PDF。");
        } catch (IOException e) {
            throw new InvalidPdfException("无法解析 PDF，文件可能已经损坏。");
        }
    }

    public List<PaperSummary> listPapers() {
        return papers.listSummaries();
    }

    public List<PaperSummary> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return listPapers();
        }
        String literal = keyword.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return papers.searchText("%" + literal + "%");
    }

    public Optional<Paper> findPaper(long id) {
        return papers.findById(id);
    }

    public Optional<Path> findPdf(long id) {
        return papers.findStorageKey(id)
                .filter(key -> key.matches("[0-9a-f-]{36}\\.pdf"))
                .map(storage::resolve)
                .filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) && Files.isReadable(path));
    }

    public static class InvalidPdfException extends IllegalArgumentException {
        public InvalidPdfException(String message) {
            super(message);
        }
    }
}
