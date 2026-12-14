package com.notesapp;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        // Keep API data separate from the migration test schemas.
        "spring.datasource.url=jdbc:postgresql://127.0.0.1:5433/notes_ci?currentSchema=notes_api_test",
        "spring.datasource.username=notes_ci",
        "spring.datasource.password=notes_ci",
        "spring.flyway.default-schema=notes_api_test",
        "spring.web.cors.allowed-origins=http://localhost:3000"
})
@AutoConfigureMockMvc
class NotesApiTest {
    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("Notes API creates, searches, updates, and deletes a tagged note in PostgreSQL")
    void createsFindsUpdatesAndDeletesTaggedNote() throws Exception {
        String response = mvc.perform(post("/api/notes").contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Study","content":"Review CI","category":"College","tags":[{"name":"school"}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags[0].name").value("school"))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.id");

        mvc.perform(get("/api/notes/search").contextPath("/api").param("keyword", "Review"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Study"));
        mvc.perform(get("/api/notes/tag/school").contextPath("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Study"));
        mvc.perform(put("/api/notes/{id}", id).contextPath("/api")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Updated","content":"Review CI","tags":[]}
                                """))
                .andExpect(status().isOk());
        mvc.perform(get("/api/notes/{id}", id).contextPath("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated"))
                .andExpect(jsonPath("$.category").value("College"));
        mvc.perform(delete("/api/notes/{id}", id).contextPath("/api"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/notes/{id}", id).contextPath("/api"))
                .andExpect(status().isNotFound());
    }
}
