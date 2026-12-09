

package com.nexusmind.graph.service;

import com.nexusmind.graph.data.GraphData;
import com.nexusmind.graph.data.GraphDataProvider;
import com.nexusmind.graph.model.GraphSnapshot;

import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DirectedPseudograph;

import org.springframework.stereotype.Service;

import java.util.*;

    @Service
    public class GraphService {

        private final GraphDataProvider dataProvider;

        public GraphService(GraphDataProvider dataProvider) {
            this.dataProvider = dataProvider;
        }

        public GraphSnapshot buildGraph() {

            Graph<GraphData.Node, DefaultEdge> graph =
                    new DirectedPseudograph<>(DefaultEdge.class);

            Map<String, GraphData.Node> nodeIndex =
                    new LinkedHashMap<>();

            // 1. Add Paper nodes
            for (GraphData.PaperData paper :
                    dataProvider.findPapers()) {

                addNode(
                        graph,
                        nodeIndex,
                        new GraphData.Node(
                                GraphData.NodeType.PAPER,
                                paper.id(),
                                paper.title()
                        )
                );
            }

            // 2. Add Note nodes
            for (GraphData.NoteData note :
                    dataProvider.findNotes()) {

                addNode(
                        graph,
                        nodeIndex,
                        new GraphData.Node(
                                GraphData.NodeType.NOTE,
                                note.id(),
                                note.title()
                        )
                );
            }

            // 3. Add relationships
            List<GraphData.LinkData> validLinks =
                    new ArrayList<>();

            for (GraphData.LinkData link :
                    dataProvider.findLinks()) {

                GraphData.Node source =
                        nodeIndex.get(link.sourceKey());

                GraphData.Node target =
                        nodeIndex.get(link.targetKey());

                if (source == null || target == null) {
                    throw new IllegalStateException(
                            "Invalid graph relationship: "
                                    + link.sourceKey()
                                    + " -> "
                                    + link.targetKey()
                    );
                }

                graph.addEdge(source, target);

                validLinks.add(link);
            }

            return new GraphSnapshot(
                    graph,
                    new ArrayList<>(nodeIndex.values()),
                    validLinks,
                    nodeIndex
            );
        }

        private void addNode(
                Graph<GraphData.Node, DefaultEdge> graph,
                Map<String, GraphData.Node> nodeIndex,
                GraphData.Node node) {

            if (nodeIndex.containsKey(node.key())) {
                throw new IllegalStateException(
                        "Duplicate graph node: " + node.key()
                );
            }

            graph.addVertex(node);
            nodeIndex.put(node.key(), node);
        }
    }

