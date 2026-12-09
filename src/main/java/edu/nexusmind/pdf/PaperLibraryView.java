package edu.nexusmind.pdf;

import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.streams.UploadHandler;
import edu.nexusmind.paper.Paper;
import edu.nexusmind.paper.PaperSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Route("papers")
@RouteAlias("")
@PageTitle("文献库 · NexusMind")
public class PaperLibraryView extends VerticalLayout {
    private static final Logger LOG = LoggerFactory.getLogger(PaperLibraryView.class);
    private static final DateTimeFormatter UPLOAD_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.systemDefault());

    private final PdfService pdfs;
    private final TextField keyword = new TextField("全文关键词");
    private final Grid<PaperSummary> grid = new Grid<>();
    private final Span status = new Span();
    private final Span count = new Span();

    public PaperLibraryView(PdfService pdfs) {
        this.pdfs = pdfs;
        setMaxWidth("72rem");
        getStyle().set("margin-inline", "auto");
        status.getElement().setAttribute("role", "status");

        Upload upload = new Upload((UploadHandler) event -> {
            try (var input = event.getInputStream()) {
                Paper paper = pdfs.upload(event.getFileName(), input);
                event.getUI().accessSynchronously(() -> {
                    keyword.clear();
                    refresh();
                    status.setText(paper.getExtractedText().isBlank()
                            ? "上传成功，PDF 中没有可提取的文本。你仍可打开阅读。"
                            : "上传成功，全文已保存。");
                });
            } catch (PdfService.InvalidPdfException failure) {
                event.getUI().accessSynchronously(() -> status.setText(failure.getMessage()));
                throw new IOException(failure.getMessage(), failure);
            } catch (IOException | RuntimeException failure) {
                LOG.error("PDF upload failed", failure);
                event.getUI().accessSynchronously(() -> status.setText("上传失败，请稍后重试。"));
                throw new IOException("上传失败，请稍后重试。", failure);
            }
        });
        upload.setMaxFiles(1);
        upload.setMaxFileSize(PdfService.MAX_UPLOAD_BYTES);
        upload.setAcceptedFileTypes("application/pdf", ".pdf");
        upload.setUploadButton(new Button("上传 PDF"));
        upload.setDropLabel(new Span("或将 PDF 拖到此处"));
        upload.addFileRejectedListener(event -> status.setText("请选择有效的 PDF，单个文件最多 10 MiB。"));
        upload.addSucceededListener(event -> upload.clearFileList());

        keyword.setMaxLength(200);
        keyword.setClearButtonVisible(true);
        keyword.setWidth("min(55vw, 24rem)");
        Button search = new Button("搜索全文", event -> refresh());
        search.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        search.addClickShortcut(Key.ENTER).listenOn(keyword);
        Button clear = new Button("显示全部", event -> {
            keyword.clear();
            refresh();
        });
        var searchBar = new HorizontalLayout(keyword, search, clear);
        searchBar.setAlignItems(Alignment.END);
        searchBar.getStyle().set("flex-wrap", "wrap");

        grid.addComponentColumn(paper -> new RouterLink(paper.title(), ReaderView.class, paper.id()))
                .setHeader("文献").setFlexGrow(2);
        grid.addColumn(paper -> UPLOAD_TIME.format(paper.uploadedAt())).setHeader("上传时间").setAutoWidth(true);
        grid.setAllRowsVisible(true);

        add(new H1("NexusMind 文献库"), new Paragraph("上传文本型 PDF 后，即可搜索全文并打开阅读。"),
                upload, new Anchor("api/papers/demo.pdf", "下载演示 PDF"), status, searchBar, count, grid);
        refresh();
    }

    private void refresh() {
        var matches = pdfs.search(keyword.getValue());
        grid.setItems(matches);
        count.setText(matches.isEmpty() ? "没有匹配的文献。" : "共 " + matches.size() + " 篇文献");
    }
}
