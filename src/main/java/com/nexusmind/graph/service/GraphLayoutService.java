package com.nexusmind.graph.service;

import com.nexusmind.graph.data.GraphData;
import com.nexusmind.graph.model.GraphSnapshot;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class GraphLayoutService {

    public GraphData.Layout calculateLayout(
            GraphSnapshot snapshot) {

        List<GraphData.Node> nodes =
                new ArrayList<>(snapshot.nodes());

        nodes.sort(
                Comparator.comparing(
                        (GraphData.Node n) -> n.type().name()
                ).thenComparing(GraphData.Node::title)
        );

        int count = nodes.size();

        if (count == 0) {
            return new GraphData.Layout(
                    900, 650, Map.of()
            );
        }

        // Adjust the radius according to node count
        double radius = Math.max(190, count * 55.0);

        int canvasSize =
                (int) Math.ceil((radius + 130) * 2);

        double centerX = canvasSize / 2.0;
        double centerY = canvasSize / 2.0;

        Map<String, GraphData.Point> positions =
                new LinkedHashMap<>();

        for (int i = 0; i < count; i++) {

            double angle =
                    -Math.PI / 2
                            + (2 * Math.PI * i / count);

            double x =
                    centerX + radius * Math.cos(angle);

            double y =
                    centerY + radius * Math.sin(angle);

            GraphData.Node node = nodes.get(i);

            positions.put(
                    node.key(),
                    new GraphData.Point(x, y)
            );
        }

        return new GraphData.Layout(
                canvasSize,
                canvasSize,
                positions
        );
    }
}
