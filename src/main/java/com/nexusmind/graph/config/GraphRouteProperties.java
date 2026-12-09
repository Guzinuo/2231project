
package com.nexusmind.graph.config;

import com.nexusmind.graph.data.GraphData;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

    @Component
    @ConfigurationProperties(prefix = "nexusmind.routes")
    public class GraphRouteProperties {

        private String paper;
        private String note;

        public String getPaper() {
            return paper;
        }

        public void setPaper(String paper) {
            this.paper = paper;
        }

        public String getNote() {
            return note;
        }

        public void setNote(String note) {
            this.note = note;
        }

        public boolean isConfigured() {
            return valid(paper) && valid(note);
        }

        private boolean valid(String pattern) {
            return pattern != null
                    && pattern.startsWith("/")
                    && !pattern.startsWith("//")
                    && pattern.contains("{id}");
        }

        public String hrefFor(GraphData.Node node) {

            String pattern =
                    node.type() == GraphData.NodeType.PAPER
                            ? paper
                            : note;

            if (!valid(pattern)) {
                return null;
            }

            String encodedId =
                    URLEncoder.encode(
                            node.id(),
                            StandardCharsets.UTF_8
                    ).replace("+", "%20");

            return pattern.replace("{id}", encodedId);
        }
    }
