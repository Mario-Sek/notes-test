package com.notesapp;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotesMigrationTest {
    private static final String TEST_URL = "jdbc:postgresql://127.0.0.1:5433/notes_ci";

    // Separate schemas let both cases start clean without touching the API test's tables.
    private final String schema = "migration_" + UUID.randomUUID().toString().replace("-", "");
    private final DriverManagerDataSource dataSource =
            new DriverManagerDataSource(TEST_URL + "?currentSchema=" + schema, "notes_ci", "notes_ci");
    private final JdbcTemplate db = new JdbcTemplate(dataSource);
    private final Flyway flyway = Flyway.configure()
            .dataSource(dataSource)
            .defaultSchema(schema)
            .baselineVersion("1")
            .load();

    @Test
    @DisplayName("Flyway creates a fresh notes database")
    void migratesEmptySchema() {
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(2);
        db.update("INSERT INTO notes (title, created_at, updated_at) VALUES ('New note', now(), now())");
        assertThat(db.queryForMap("SELECT title, category FROM notes"))
                .containsEntry("title", "New note")
                .containsEntry("category", null);
    }

    @Test
    @DisplayName("Flyway keeps old notes and tags after an explicit baseline")
    void migratesPopulatedHibernateSchema() {
        new JdbcTemplate(new DriverManagerDataSource(TEST_URL, "notes_ci", "notes_ci"))
                .execute("CREATE SCHEMA " + schema);

        // A fixture based on the old Hibernate DDL, independent of the new V1 migration.
        db.execute("""
                CREATE TABLE notes (
                    created_at timestamp(6) NOT NULL,
                    id bigserial PRIMARY KEY,
                    updated_at timestamp(6) NOT NULL,
                    content text,
                    title varchar(255) NOT NULL
                );
                CREATE TABLE tags (
                    id bigserial PRIMARY KEY,
                    name varchar(255) NOT NULL UNIQUE
                );
                CREATE TABLE note_tags (
                    note_id bigint NOT NULL REFERENCES notes (id),
                    tag_id bigint NOT NULL REFERENCES tags (id),
                    PRIMARY KEY (note_id, tag_id)
                );
                INSERT INTO notes (title, created_at, updated_at) VALUES ('Old note', now(), now());
                INSERT INTO tags (name) VALUES ('school');
                INSERT INTO note_tags (note_id, tag_id) VALUES (1, 1);
                """);

        assertThatThrownBy(() -> flyway.migrate())
                .isInstanceOf(FlywayException.class)
                .hasMessageContaining("non-empty schema")
                .hasMessageContaining("baseline");

        flyway.baseline();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);

        assertThat(db.queryForMap("""
                SELECT notes.id, notes.title, notes.content, notes.category, tags.name
                FROM notes JOIN note_tags ON notes.id = note_tags.note_id
                JOIN tags ON tags.id = note_tags.tag_id
                """))
                .containsEntry("id", 1L)
                .containsEntry("title", "Old note")
                .containsEntry("content", null)
                .containsEntry("category", null)
                .containsEntry("name", "school");
    }
}
