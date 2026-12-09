package edu.nexusmind.pdf;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.IFrame;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.VaadinService;

@Route("papers/read")
@PageTitle("PDF 阅读 · NexusMind")
public class ReaderView extends VerticalLayout implements HasUrlParameter<Long> {
    private final PdfService pdfs;

    public ReaderView(PdfService pdfs) {
        this.pdfs = pdfs;
        setMaxWidth("82rem");
        getStyle().set("margin-inline", "auto");
    }

    @Override
    public void setParameter(BeforeEvent event, Long id) {
        removeAll();
        add(new RouterLink("返回文献库", PaperLibraryView.class));
        var paper = pdfs.findPaper(id);
        if (paper.isEmpty()) {
            add(new H1("找不到文献"));
            return;
        }

        add(new H1(paper.get().getTitle()));
        if (pdfs.findPdf(id).isEmpty()) {
            add(new Paragraph("本地 PDF 文件缺失或无法读取。"));
            return;
        }

        String url = VaadinService.getCurrentRequest().getContextPath() + "/api/papers/" + id + "/pdf";
        Anchor open = new Anchor(url, "在新标签页打开 PDF");
        open.setTarget("_blank");
        open.getElement().setAttribute("rel", "noopener");
        IFrame viewer = new IFrame(url);
        viewer.getElement().setAttribute("title", "PDF 阅读器");
        viewer.setWidthFull();
        viewer.setHeight("75vh");
        viewer.getStyle().set("border", "1px solid var(--lumo-contrast-20pct)");
        add(open, viewer);
    }
}
