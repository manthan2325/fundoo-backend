package org.example.batch;

import org.example.batch.dto.NoteExcelRow;
import org.example.entity.NoteEntity;
import org.example.entity.UserEntity;
import org.example.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class NoteExcelItemProcessor implements ItemProcessor<NoteExcelRow, NoteEntity> {

    private static final Logger log = LoggerFactory.getLogger(NoteExcelItemProcessor.class);

    private final UserRepository userRepository;

    public NoteExcelItemProcessor(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public NoteEntity process(NoteExcelRow row) {
        if (row == null || row.title() == null || row.title().isBlank()
                || row.ownerEmail() == null || row.ownerEmail().isBlank()) {
            log.warn("Skipping invalid Excel note row: {}", row);
            return null;
        }

        String normalizedEmail = row.ownerEmail().trim().toLowerCase(Locale.ROOT);
        UserEntity owner = userRepository.findByEmail(normalizedEmail).orElse(null);
        if (owner == null) {
            log.warn("Skipping note '{}' because owner '{}' was not found",
                    row.title(), normalizedEmail);
            return null;
        }

        NoteEntity note = new NoteEntity();
        note.setTitle(row.title().trim());
        note.setDescription(row.description() != null ? row.description().trim() : "");
        note.setPinned(row.pinned());
        note.setArchived(row.archived());
        note.setTrashed(false);
        note.setUser(owner);
        return note;
    }
}
