-- =====================================================================
-- One-time upgrade for a database created by the first EduRank version.
-- New installations do NOT need this file (Hibernate creates the schema).
--
-- Run it once, BEFORE starting the new version:
--   psql -U postgres -d edurank -f db/upgrade-existing-database.sql
-- Make a backup first:
--   pg_dump -U postgres edurank > edurank-backup.sql
-- =====================================================================

BEGIN;

-- 1. Major choices keep their priority order in a new column.
--    Existing rows are numbered in their stored (insertion) order.
ALTER TABLE student_choices ADD COLUMN IF NOT EXISTS priority integer;

UPDATE student_choices sc
SET priority = numbered.rn
FROM (
    SELECT ctid,
           row_number() OVER (PARTITION BY student_id ORDER BY ctid) - 1 AS rn
    FROM student_choices
) numbered
WHERE sc.ctid = numbered.ctid
  AND sc.priority IS NULL;

ALTER TABLE student_choices ALTER COLUMN priority SET NOT NULL;

-- 2. Admin accounts no longer take part in admission.
UPDATE student
SET status = NULL,
    approved = TRUE,
    admitted_major = NULL
WHERE role = 'ADMIN';

-- 3. A student whose exam was closed without a score now gets 0,
--    so the "one exam per student" rule is consistent with old data.
UPDATE student s
SET score = 0
WHERE s.role = 'STUDENT'
  AND s.score IS NULL
  AND EXISTS (
      SELECT 1 FROM exam_session es
      WHERE es.student_id = s.id AND es.status = 'FINISHED'
  );

-- 4. Placements made by the old algorithm are not reliable (students
--    without a score were ranked first). Reset them; run
--    POST /api/admission/calculate again after the upgrade.
UPDATE student
SET admitted_major = NULL,
    approved = FALSE,
    status = 'Gözləyir'
WHERE role = 'STUDENT';

COMMIT;

-- 5. MANUAL CHECK: the old version decreased major.quota on every
--    admission run, so the stored quotas may be too low. Review them:
--      SELECT id, name, quota FROM major;
--    and correct them with PUT /api/majors/{id}.
