package com.notesapp;

import com.notesapp.model.Note;
import com.notesapp.model.Tag;
import com.notesapp.repository.NoteRepository;
import com.notesapp.repository.TagRepository;
import com.notesapp.service.NoteService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {
    @Mock
    private NoteRepository noteRepository;

    @Mock
    private TagRepository tagRepository;

    @InjectMocks
    private NoteService noteService;

    @Test
    @DisplayName("Creating a note reuses an existing tag")
    void creatingNoteReusesExistingTag() {
        Note note = new Note("Study", "Review CI");
        note.getTags().add(new Tag("school"));
        Tag existingTag = new Tag("school");
        when(tagRepository.findByName("school")).thenReturn(Optional.of(existingTag));

        noteService.createNote(note);

        assertThat(note.getTags()).containsExactly(existingTag);
        verify(noteRepository).save(note);
    }
}
