package com.nexusmind.graph.view;

import com.nexusmind.graph.data.GraphData;
import com.nexusmind.graph.model.GraphSnapshot;
import com.nexusmind.graph.service.GraphService;
import com.nexusmind.graph.service.StatisticsService;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;

import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import com.vaadin.flow.server.StreamResource;

import java.io.ByteArrayInputStream;
import java.util.List;

    @Route("graph/statistics")
    @PageTitle("NexusMind Statistics")
    public class StatisticsView extends VerticalLayout {

        public StatisticsView(
                GraphService graphService,
                StatisticsService statisticsService) {

            setWidthFull();
            setPadding(true);
            setSpacing(true);

            add(new H2("NexusMind Statistics"));

            add(new Anchor(
                    "/graph",
                    "Back to Knowledge Graph"
            ));

            // Build graph data
            GraphSnapshot snapshot =
                    graphService.buildGraph();

            // Generate three PNG charts
            List<GraphData.ChartImage> charts =
                    statisticsService.generateAll(snapshot);

            // Display charts using Vaadin Image
            for (GraphData.ChartImage chart : charts) {

                add(new H3(chart.title()));

                StreamResource resource =
                        new StreamResource(
                                chart.fileName(),
                                () -> new ByteArrayInputStream(
                                        chart.png()
                                )
                        );

                Image image = new Image(
                        resource,
                        chart.title()
                );

                image.setWidth("100%");

                image.getStyle()
                        .set("max-width", "900px")
                        .set("height", "auto");

                add(image);
            }
        }
    }


