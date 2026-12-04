package org.example.batch.dto;

public record NoteExcelRow(
        String title,
        String description,
        String ownerEmail,
        boolean pinned,
        boolean archived
) {
}
