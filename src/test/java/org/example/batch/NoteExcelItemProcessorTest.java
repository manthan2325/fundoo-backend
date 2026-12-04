package org.example.batch;

import org.example.batch.dto.NoteExcelRow;
import org.example.entity.NoteEntity;
import org.example.entity.UserEntity;
import org.example.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoteExcelItemProcessorTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private NoteExcelItemProcessor processor;

    @Test
    void process_validRow_returnsNoteEntityWithOwner() {
        UserEntity owner = new UserEntity();
        owner.setId(1L);
        owner.setEmail("rohan@example.com");

        when(userRepository.findByEmail("rohan@example.com"))
                .thenReturn(Optional.of(owner));

        NoteExcelRow row = new NoteExcelRow(
                "  Sprint Plan  ", "  Finalize tasks  ", "Rohan@Example.com", true, false);

        NoteEntity result = processor.process(row);

        assertNotNull(result);
        assertEquals("Sprint Plan", result.getTitle());
        assertEquals("Finalize tasks", result.getDescription());
        assertTrue(result.isPinned());
        assertFalse(result.isArchived());
        assertFalse(result.isTrashed());
        assertEquals(owner, result.getUser());
    }

    @Test
    void process_blankTitle_returnsNullToSkipRow() {
        NoteExcelRow row = new NoteExcelRow(" ", "Desc", "rohan@example.com", false, false);
        assertNull(processor.process(row));
    }

    @Test
    void process_unknownOwner_returnsNullToSkipRow() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        NoteExcelRow row = new NoteExcelRow("Title", "Desc", "missing@example.com", false, false);
        assertNull(processor.process(row));
    }
}
