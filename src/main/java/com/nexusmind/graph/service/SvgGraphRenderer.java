package com.nexusmind.graph.service;

import com.nexusmind.graph.config.GraphRouteProperties;
import com.nexusmind.graph.data.GraphData;
import com.nexusmind.graph.model.GraphSnapshot;

import org.springframework.stereotype.Service;

    @Service
    public class SvgGraphRenderer {

        private static final double NODE_RADIUS = 48;

        public String render(
                GraphSnapshot snapshot,
                GraphData.Layout layout,
                GraphRouteProperties routes) {

            StringBuilder svg = new StringBuilder();

            svg.append("""
    <svg xmlns="http://www.w3.org/2000/svg"
    width="100%%"
    height="500"
    viewBox="0 0 %d %d"
    preserveAspectRatio="xMidYMid meet"
    role="img">
    """.formatted(
                    layout.width(),
                    layout.height()
            ));

            svg.append("""
            <defs>
                <marker id="arrow"
                    markerWidth="10"
                    markerHeight="10"
                    refX="8"
                    refY="3"
                    orient="auto">
                    <path d="M0,0 L0,6 L9,3 Z"
                        fill="#64748b"/>
                </marker>
            </defs>
            """);

            // Background
            svg.append("""
            <rect width="100%" height="100%"
                fill="#ffffff"/>
            """);

            // 1. Draw relationships first
            for (GraphData.LinkData link : snapshot.links()) {

                GraphData.Node source =
                        snapshot.nodeIndex().get(
                                link.sourceKey()
                        );

                GraphData.Node target =
                        snapshot.nodeIndex().get(
                                link.targetKey()
                        );

                GraphData.Point start =
                        layout.positions().get(source.key());

                GraphData.Point end =
                        layout.positions().get(target.key());

                if (start == null || end == null) {
                    continue;
                }

                double dx = end.x() - start.x();
                double dy = end.y() - start.y();

                double distance = Math.sqrt(dx * dx + dy * dy);

                if (distance < 1) {
                    continue;
                }

                double x1 = start.x()
                        + dx / distance * NODE_RADIUS;

                double y1 = start.y()
                        + dy / distance * NODE_RADIUS;

                double x2 = end.x()
                        - dx / distance * NODE_RADIUS;

                double y2 = end.y()
                        - dy / distance * NODE_RADIUS;

                svg.append("""
                <line x1="%s" y1="%s"
                    x2="%s" y2="%s"
                    stroke="#94a3b8"
                    stroke-width="2"
                    marker-end="url(#arrow)"/>
                """.formatted(
                        number(x1),
                        number(y1),
                        number(x2),
                        number(y2)
                ));

                // Relationship label
                double midX = (x1 + x2) / 2;
                double midY = (y1 + y2) / 2;

                svg.append("""
                <text x="%s" y="%s"
                    font-size="11"
                    text-anchor="middle"
                    fill="#475569">
                    %s
                </text>
                """.formatted(
                        number(midX),
                        number(midY - 6),
                        escape(link.label())
                ));
            }

            // 2. Draw nodes
            for (GraphData.Node node : snapshot.nodes()) {

                GraphData.Point point =
                        layout.positions().get(node.key());

                if (point == null) {
                    continue;
                }

                boolean isPaper =
                        node.type() == GraphData.NodeType.PAPER;

                String fill = isPaper
                        ? "#dbeafe"
                        : "#dcfce7";

                String stroke = isPaper
                        ? "#2563eb"
                        : "#16a34a";

                String href = routes.hrefFor(node);

                // Add clickable link if route is configured
                if (href != null) {
                    svg.append("""
                    <a href="%s" target="_top">
                    """.formatted(escape(href)));
                }

                svg.append("""
                <g>
                    <circle cx="%s" cy="%s"
                        r="%s"
                        fill="%s"
                        stroke="%s"
                        stroke-width="2"/>
                    """.formatted(
                        number(point.x()),
                        number(point.y()),
                        number(NODE_RADIUS),
                        fill,
                        stroke
                ));

                // Node title
                svg.append("""
                <text x="%s" y="%s"
                    text-anchor="middle"
                    font-size="12"
                    font-weight="bold"
                    fill="#1e293b">
                    %s
                </text>
                """.formatted(
                        number(point.x()),
                        number(point.y() - 3),
                        escape(shortText(node.title(), 14))
                ));

                // Node type
                svg.append("""
                <text x="%s" y="%s"
                    text-anchor="middle"
                    font-size="10"
                    fill="#475569">
                    %s
                </text>
                """.formatted(
                        number(point.x()),
                        number(point.y() + 15),
                        node.type().name()
                ));

                svg.append("</g>");

                if (href != null) {
                    svg.append("</a>");
                }
            }

            svg.append("</svg>");

            return svg.toString();
        }

        private String shortText(String text, int maxLength) {

            if (text.length() <= maxLength) {
                return text;
            }

            return text.substring(0, maxLength - 1) + "…";
        }

        private String number(double value) {
            return String.format(
                    java.util.Locale.ROOT,
                    "%.2f",
                    value
            );
        }

        // Escape XML content to prevent malformed SVG
        private String escape(String text) {

            if (text == null) {
                return "";
            }

            return text
                    .replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&apos;");
        }
    }

