package org.example.service.impl;

import org.example.dto.request.NoteRequestDto;
import org.example.dto.response.NoteResponseDto;
import org.example.entity.NoteEntity;
import org.example.entity.UserEntity;
import org.example.repository.NoteRepository;
import org.example.repository.UserRepository;
import org.example.service.NoteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        NoteServiceImplCacheTest.CacheTestConfig.class,
        NoteServiceImpl.class
})
class NoteServiceImplCacheTest {

    @Configuration
    @EnableCaching
    static class CacheTestConfig {
        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("noteById", "notes");
        }
    }

    @Autowired
    private NoteService noteService;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private NoteRepository noteRepository;

    @MockitoBean
    private UserRepository userRepository;

    private UserEntity user;
    private NoteEntity note;

    @BeforeEach
    void setUp() {
        Cache noteByIdCache = cacheManager.getCache("noteById");
        Cache notesCache = cacheManager.getCache("notes");
        if (noteByIdCache != null) noteByIdCache.clear();
        if (notesCache != null) notesCache.clear();

        user = new UserEntity();
        user.setId(1L);
        user.setFirstName("Rohan");
        user.setEmail("rohan@example.com");
        user.setPassword("hashed");

        note = new NoteEntity();
        note.setId(10L);
        note.setTitle("Initial Title");
        note.setDescription("Initial Desc");
        note.setUser(user);
    }

    @Test
    void getNoteById_cachesResultOnFirstCall() {
        when(noteRepository.findById(10L)).thenReturn(Optional.of(note));

        NoteResponseDto first = noteService.getNoteById(10L, 1L);
        NoteResponseDto second = noteService.getNoteById(10L, 1L);

        assertEquals("Initial Title", first.title());
        assertEquals(first, second);
        verify(noteRepository, times(1)).findById(10L);
    }

    @Test
    void getActiveNotes_cachesListAndEvictsOnCreateNote() {
        when(noteRepository.findByUserIdAndArchivedFalseAndTrashedFalse(1L))
                .thenReturn(List.of(note));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(noteRepository.save(any(NoteEntity.class))).thenReturn(note);

        // First call populates cache; second call hits cache
        noteService.getActiveNotes(1L);
        noteService.getActiveNotes(1L);
        verify(noteRepository, times(1))
                .findByUserIdAndArchivedFalseAndTrashedFalse(1L);

        // Creating a note evicts "notes" cache
        noteService.createNote(new NoteRequestDto("New", "Body"), 1L);

        // Next call must hit repository again
        noteService.getActiveNotes(1L);
        verify(noteRepository, times(2))
                .findByUserIdAndArchivedFalseAndTrashedFalse(1L);
    }

    @Test
    void updateNote_updatesNoteByIdCacheViaCachePutAndEvictsNotesCache() {
        when(noteRepository.findById(10L)).thenReturn(Optional.of(note));
        when(noteRepository.findByUserIdAndArchivedFalseAndTrashedFalse(1L))
                .thenReturn(List.of(note));
        when(noteRepository.save(any(NoteEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        // Populate both caches
        noteService.getNoteById(10L, 1L);
        noteService.getActiveNotes(1L);

        // Update note: should refresh noteById via @CachePut and evict notes
        NoteResponseDto updated = noteService.updateNote(
                10L, new NoteRequestDto("Updated Title", "Updated Desc"), 1L);
        assertEquals("Updated Title", updated.title());

        // Subsequent getNoteById should return updated DTO from cache without extra DB call
        NoteResponseDto cached = noteService.getNoteById(10L, 1L);
        assertEquals("Updated Title", cached.title());
        // 1 from initial getNoteById + 1 from updateNote (not 3)
        verify(noteRepository, times(2)).findById(10L);

        // notes list cache was evicted, so getActiveNotes hits repository again
        noteService.getActiveNotes(1L);
        verify(noteRepository, times(2))
                .findByUserIdAndArchivedFalseAndTrashedFalse(1L);
    }

    @Test
    void archiveAndPinAndTrash_refreshNoteByIdCacheAndEvictNotesCache() {
        when(noteRepository.findById(10L)).thenReturn(Optional.of(note));
        when(noteRepository.save(any(NoteEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        noteService.archiveNote(10L, 1L);
        assertTrue(noteService.getNoteById(10L, 1L).archived());

        noteService.pinNote(10L, 1L);
        assertTrue(noteService.getNoteById(10L, 1L).pinned());

        noteService.trashNote(10L, 1L);
        assertTrue(noteService.getNoteById(10L, 1L).trashed());

        // getNoteById never had to hit findById because @CachePut kept noteById warm
        verify(noteRepository, times(3)).findById(10L);
    }

    @Test
    void deleteNote_evictsBothNoteByIdAndNotesCaches() {
        when(noteRepository.findById(10L)).thenReturn(Optional.of(note));
        when(noteRepository.findByUserIdAndArchivedFalseAndTrashedFalse(1L))
                .thenReturn(List.of(note));

        noteService.getNoteById(10L, 1L);
        noteService.getActiveNotes(1L);

        noteService.deleteNote(10L, 1L);

        assertNull(cacheManager.getCache("noteById").get("id:1:10"));
        noteService.getNoteById(10L, 1L);
        noteService.getActiveNotes(1L);

        // 1 initial + 1 delete + 1 after eviction = 3
        verify(noteRepository, times(3)).findById(10L);
        verify(noteRepository, times(2))
                .findByUserIdAndArchivedFalseAndTrashedFalse(1L);
    }
}
