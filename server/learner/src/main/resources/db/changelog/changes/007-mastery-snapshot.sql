--liquibase formatted sql

--  What mastery required at the moment it was granted.
--
--  This is the only genuinely new information in the redesign - everything else
--  is derivable. Without it, mastery is re-evaluated against TODAY'S
--  applicability, so improving the data revokes earned progress: filling the
--  586 withheld verb paradigms raises those words from 2 applicable kinds to 5,
--  which would un-master 586 catalog entries (15%), including 88% of
--  "Essentials 4: Verbs 151-200" and 100% of "Tech 3: Doing things online".
--  A learner who finished a list would find it unfinished after a content
--  update.
--
--  Mastery is a historical statement about what the learner demonstrated. New
--  data should surface as new material to practise, never as lost progress.

--changeset artgr:007-mastery-snapshot
ALTER TABLE list_progress
    ADD COLUMN mastered_at    timestamptz,
    ADD COLUMN mastered_kinds text[];

COMMENT ON COLUMN list_progress.mastered_at IS
    'When every applicable kind had been answered correctly across >= 3 distinct sessions. NULL = not yet mastered.';
COMMENT ON COLUMN list_progress.mastered_kinds IS
    'The applicable kind set AS IT STOOD when mastery was granted. Later data that widens applicability must not revoke it - compare against this, not against current applicability.';

--rollback ALTER TABLE list_progress DROP COLUMN IF EXISTS mastered_kinds;
--rollback ALTER TABLE list_progress DROP COLUMN IF EXISTS mastered_at;
