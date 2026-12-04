package org.example.batch;

import org.example.entity.NoteEntity;
import org.example.repository.NoteRepository;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.stereotype.Component;

@Component
public class NoteBatchWriter implements ItemWriter<NoteEntity> {

    private final NoteRepository noteRepository;

    public NoteBatchWriter(NoteRepository noteRepository) {
        this.noteRepository = noteRepository;
    }

    @Override
    public void write(Chunk<? extends NoteEntity> chunk) {
        noteRepository.saveAll(chunk.getItems());
    }
}
