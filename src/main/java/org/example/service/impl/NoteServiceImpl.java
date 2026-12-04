package org.example.service.impl;

import org.example.dto.request.NoteRequestDto;
import org.example.dto.response.NoteResponseDto;
import org.example.entity.NoteEntity;
import org.example.entity.UserEntity;
import org.example.exception.NoteNotFoundException;
import org.example.exception.UserNotFoundException;
import org.example.messaging.EventPublisher;
import org.example.messaging.event.NoteAuditEvent;
import org.example.repository.NoteRepository;
import org.example.repository.UserRepository;
import org.example.service.NoteService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class NoteServiceImpl implements NoteService {

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final EventPublisher eventPublisher;

    public NoteServiceImpl(NoteRepository noteRepository,
                           UserRepository userRepository,
                           EventPublisher eventPublisher) {
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @CacheEvict(cacheNames = "notes", allEntries = true)
    public NoteResponseDto createNote(NoteRequestDto request, Long userId) {

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found"));

        NoteEntity note = new NoteEntity();
        note.setTitle(request.title());
        note.setDescription(request.description());
        note.setUser(user);

        NoteEntity saved = noteRepository.save(note);
        eventPublisher.publishAuditEvent(new NoteAuditEvent(saved.getId(), userId, "NOTE_CREATED"));
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "notes", key = "'all:' + #userId")
    public List<NoteResponseDto> getAllNotes(Long userId) {

        return noteRepository.findByUserId(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "notes", key = "'active:' + #userId")
    public List<NoteResponseDto> getActiveNotes(Long userId) {

        return noteRepository
                .findByUserIdAndArchivedFalseAndTrashedFalse(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "notes", key = "'archived:' + #userId")
    public List<NoteResponseDto> getArchivedNotes(Long userId) {

        return noteRepository
                .findByUserIdAndArchivedTrueAndTrashedFalse(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "notes", key = "'trashed:' + #userId")
    public List<NoteResponseDto> getTrashedNotes(Long userId) {

        return noteRepository.findByUserIdAndTrashedTrue(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(
            cacheNames = "noteById",
            key = "'id:' + #userId + ':' + #noteId"
    )
    public NoteResponseDto getNoteById(Long noteId, Long userId) {

        return mapToResponse(getOwnedNote(noteId, userId));
    }

    @Override
    @Caching(
            put = @CachePut(cacheNames = "noteById", key = "'id:' + #userId + ':' + #noteId"),
            evict = @CacheEvict(cacheNames = "notes", allEntries = true)
    )
    public NoteResponseDto updateNote(
            Long noteId, NoteRequestDto request, Long userId) {

        NoteEntity note = getOwnedNote(noteId, userId);

        note.setTitle(request.title());
        note.setDescription(request.description());

        return mapToResponse(noteRepository.save(note));
    }

    @Override
    @Caching(evict = {
            @CacheEvict(cacheNames = "noteById", key = "'id:' + #userId + ':' + #noteId"),
            @CacheEvict(cacheNames = "notes", allEntries = true)
    })
    public void deleteNote(Long noteId, Long userId) {

        NoteEntity note = getOwnedNote(noteId, userId);
        noteRepository.delete(note);
        eventPublisher.publishAuditEvent(new NoteAuditEvent(noteId, userId, "NOTE_DELETED"));
    }

    @Override
    @Caching(
            put = @CachePut(cacheNames = "noteById", key = "'id:' + #userId + ':' + #noteId"),
            evict = @CacheEvict(cacheNames = "notes", allEntries = true)
    )
    public NoteResponseDto archiveNote(Long noteId, Long userId) {

        NoteEntity note = getOwnedNote(noteId, userId);
        note.setArchived(true);

        NoteEntity saved = noteRepository.save(note);
        eventPublisher.publishAuditEvent(new NoteAuditEvent(saved.getId(), userId, "NOTE_ARCHIVED"));
        return mapToResponse(saved);
    }

    @Override
    @Caching(
            put = @CachePut(cacheNames = "noteById", key = "'id:' + #userId + ':' + #noteId"),
            evict = @CacheEvict(cacheNames = "notes", allEntries = true)
    )
    public NoteResponseDto unarchiveNote(Long noteId, Long userId) {

        NoteEntity note = getOwnedNote(noteId, userId);
        note.setArchived(false);

        return mapToResponse(noteRepository.save(note));
    }

    @Override
    @Caching(
            put = @CachePut(cacheNames = "noteById", key = "'id:' + #userId + ':' + #noteId"),
            evict = @CacheEvict(cacheNames = "notes", allEntries = true)
    )
    public NoteResponseDto pinNote(Long noteId, Long userId) {

        NoteEntity note = getOwnedNote(noteId, userId);
        note.setPinned(true);

        return mapToResponse(noteRepository.save(note));
    }

    @Override
    @Caching(
            put = @CachePut(cacheNames = "noteById", key = "'id:' + #userId + ':' + #noteId"),
            evict = @CacheEvict(cacheNames = "notes", allEntries = true)
    )
    public NoteResponseDto unpinNote(Long noteId, Long userId) {

        NoteEntity note = getOwnedNote(noteId, userId);
        note.setPinned(false);

        return mapToResponse(noteRepository.save(note));
    }

    @Override
    @Caching(
            put = @CachePut(cacheNames = "noteById", key = "'id:' + #userId + ':' + #noteId"),
            evict = @CacheEvict(cacheNames = "notes", allEntries = true)
    )
    public NoteResponseDto trashNote(Long noteId, Long userId) {

        NoteEntity note = getOwnedNote(noteId, userId);
        note.setTrashed(true);

        return mapToResponse(noteRepository.save(note));
    }

    @Override
    @Caching(
            put = @CachePut(cacheNames = "noteById", key = "'id:' + #userId + ':' + #noteId"),
            evict = @CacheEvict(cacheNames = "notes", allEntries = true)
    )
    public NoteResponseDto restoreNote(Long noteId, Long userId) {

        NoteEntity note = getOwnedNote(noteId, userId);
        note.setTrashed(false);

        return mapToResponse(noteRepository.save(note));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(
            cacheNames = "notes",
            key = "'search:' + #userId + ':' + #keyword"
    )
    public List<NoteResponseDto> searchNotes(Long userId, String keyword) {

        return noteRepository
                .findByUserIdAndTitleContainingIgnoreCase(userId, keyword)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private NoteEntity getOwnedNote(Long noteId, Long userId) {

        NoteEntity note = noteRepository.findById(noteId)
                .orElseThrow(() ->
                        new NoteNotFoundException("Note not found"));

        if (!note.getUser().getId().equals(userId)) {
            throw new NoteNotFoundException("Note not found");
        }

        return note;
    }

    private NoteResponseDto mapToResponse(NoteEntity note) {

        return new NoteResponseDto(
                note.getId(),
                note.getTitle(),
                note.getDescription(),
                note.isPinned(),
                note.isArchived(),
                note.isTrashed()
        );
    }
}