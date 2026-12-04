package org.example.dto.response;

import java.io.Serializable;

public record NoteResponseDto(
        Long id,
        String title,
        String description,
        boolean pinned,
        boolean archived,
        boolean trashed
) implements Serializable {

    private static final long serialVersionUID = 1L;
}
