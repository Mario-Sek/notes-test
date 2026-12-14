-- Match the PostgreSQL schema created by the original Hibernate mappings.
CREATE TABLE notes (
    id bigserial PRIMARY KEY,
    title varchar(255) NOT NULL,
    content text,
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL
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
