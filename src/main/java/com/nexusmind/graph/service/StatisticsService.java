package com.nexusmind.graph.service;

import com.nexusmind.graph.data.GraphData;
import com.nexusmind.graph.model.GraphSnapshot;

import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.BitmapEncoder;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import java.util.*;

@Service
    public class StatisticsService {

        private final Path outputDirectory;

        public StatisticsService(
                @Value("${nexusmind.graph.chart-output-dir:data/generated/charts}")
                String outputDirectory) {

            this.outputDirectory = Path.of(outputDirectory);
        }

        public List<GraphData.ChartImage> generateAll(
                GraphSnapshot snapshot) {

            try {

                Files.createDirectories(outputDirectory);

                List<GraphData.ChartImage> charts =
                        new ArrayList<>();

                charts.add(generateNodeChart(snapshot));

                charts.add(generateRelationshipChart(snapshot));

                charts.add(generateDegreeChart(snapshot));

                return charts;

            } catch (IOException e) {

                throw new IllegalStateException(
                        "Failed to generate statistics charts",
                        e
                );
            }
        }

        // Chart 1: Paper and Note distribution
        private GraphData.ChartImage generateNodeChart(
                GraphSnapshot snapshot) throws IOException {

            int paperCount = (int) snapshot.nodes()
                    .stream()
                    .filter(n ->
                            n.type() == GraphData.NodeType.PAPER
                    )
                    .count();

            int noteCount = (int) snapshot.nodes()
                    .stream()
                    .filter(n ->
                            n.type() == GraphData.NodeType.NOTE
                    )
                    .count();

            CategoryChart chart = createChart(
                    "Paper and Note Distribution",
                    "Node Type",
                    "Number of Nodes"
            );

            chart.addSeries(
                    "Count",
                    List.of("Paper", "Note"),
                    List.of(paperCount, noteCount)
            );

            return saveChart(
                    chart,
                    "node-distribution.png"
            );
        }

        // Chart 2: Relationship type distribution
        private GraphData.ChartImage generateRelationshipChart(
                GraphSnapshot snapshot) throws IOException {

            Map<String, Integer> relationshipCounts =
                    new TreeMap<>();

            for (GraphData.LinkData link : snapshot.links()) {

                relationshipCounts.merge(
                        link.label(),
                        1,
                        Integer::sum
                );
            }

            if (relationshipCounts.isEmpty()) {
                relationshipCounts.put("No relationships", 0);
            }

            CategoryChart chart = createChart(
                    "Relationship Distribution",
                    "Relationship Type",
                    "Number of Relationships"
            );

            chart.addSeries(
                    "Count",
                    new ArrayList<>(relationshipCounts.keySet()),
                    new ArrayList<>(relationshipCounts.values())
            );

            return saveChart(
                    chart,
                    "relationship-distribution.png"
            );
        }

        // Chart 3: Top 10 nodes by degree
        private GraphData.ChartImage generateDegreeChart(
                GraphSnapshot snapshot) throws IOException {

            Map<String, Integer> degreeMap =
                    new HashMap<>();

            for (GraphData.Node node : snapshot.nodes()) {
                degreeMap.put(node.key(), 0);
            }

            // Count incoming and outgoing relationships
            for (GraphData.LinkData link : snapshot.links()) {

                degreeMap.merge(
                        link.sourceKey(),
                        1,
                        Integer::sum
                );

                degreeMap.merge(
                        link.targetKey(),
                        1,
                        Integer::sum
                );
            }

            List<GraphData.Node> rankedNodes =
                    new ArrayList<>(snapshot.nodes());

            rankedNodes.sort(
                    Comparator
                            .comparingInt(
                                    (GraphData.Node n) ->
                                            degreeMap.getOrDefault(n.key(), 0)
                            )
                            .reversed()
                            .thenComparing(GraphData.Node::title)
            );

            List<String> labels = new ArrayList<>();
            List<Integer> values = new ArrayList<>();

            for (GraphData.Node node :
                    rankedNodes.stream().limit(10).toList()) {

                String title = node.title();

                if (title.length() > 15) {
                    title = title.substring(0, 14) + "…";
                }

                labels.add(
                        title + " (" + node.type().name() + ")"
                );

                values.add(
                        degreeMap.getOrDefault(node.key(), 0)
                );
            }

            if (labels.isEmpty()) {
                labels.add("No nodes");
                values.add(0);
            }

            CategoryChart chart = createChart(
                    "Top 10 Most Connected Nodes",
                    "Node",
                    "Degree"
            );

            chart.addSeries(
                    "Degree",
                    labels,
                    values
            );

            return saveChart(
                    chart,
                    "top-connected-nodes.png"
            );
        }

        private CategoryChart createChart(
                String title,
                String xAxis,
                String yAxis) {

            CategoryChart chart =
                    new CategoryChartBuilder()
                            .width(900)
                            .height(500)
                            .title(title)
                            .xAxisTitle(xAxis)
                            .yAxisTitle(yAxis)
                            .build();

            chart.getStyler().setLegendVisible(false);

            return chart;
        }

        private GraphData.ChartImage saveChart(
                CategoryChart chart,
                String fileName) throws IOException {

            byte[] png = BitmapEncoder.getBitmapBytes(
                    chart,
                    BitmapEncoder.BitmapFormat.PNG
            );

            Path file = outputDirectory.resolve(fileName);

            Files.write(file, png);

            String title = chart.getTitle();

            return new GraphData.ChartImage(
                    title,
                    fileName,
                    png
            );
        }
    }


