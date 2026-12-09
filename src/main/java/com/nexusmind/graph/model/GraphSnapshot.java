package com.nexusmind.graph.model;



import com.nexusmind.graph.data.GraphData;

import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultEdge;

import java.util.List;
import java.util.Map;

    public record GraphSnapshot(
            Graph<GraphData.Node, DefaultEdge> graph,
            List<GraphData.Node> nodes,
            List<GraphData.LinkData> links,
            Map<String, GraphData.Node> nodeIndex) {

        public GraphSnapshot {
            nodes = List.copyOf(nodes);
            links = List.copyOf(links);
            nodeIndex = Map.copyOf(nodeIndex);
        }
    }

