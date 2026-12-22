--liquibase formatted sql

--  The two columns the catalog screen needs and `list` never had.
--
--  topic_list_catalog.csv carries a one-line description and a topic group for
--  each of the 204 lists ("Essentials", "Food & drink", "Society"), and
--  doc/app-info/UI/list catalog.md calls for both. Without them, loading the
--  catalog would discard everything except the name.
--
--  `topic_group`, not `group`: GROUP is a reserved word, and a column that has
--  to be quoted at every use is a standing trip hazard.

--changeset artgr:010-list-description-and-group
ALTER TABLE list
    ADD COLUMN description  text,
    ADD COLUMN topic_group  text;

COMMENT ON COLUMN list.description IS
    'One-line summary shown on the catalog card. Authored content from topic_list_catalog.csv, not generated.';
COMMENT ON COLUMN list.topic_group IS
    'Catalog grouping for browse ("Essentials", "Food & drink"). Flat text, not a FK - the groups are an editorial arrangement of the catalog, not an entity with its own identity.';

CREATE INDEX list_topic_group_idx ON list (topic_group);

--rollback DROP INDEX IF EXISTS list_topic_group_idx;
--rollback ALTER TABLE list DROP COLUMN IF EXISTS topic_group;
--rollback ALTER TABLE list DROP COLUMN IF EXISTS description;
