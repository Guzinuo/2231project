package edu.nexusmind.paper;

import java.time.Instant;

public record PaperSummary(Long id, String title, Instant uploadedAt) {
}
