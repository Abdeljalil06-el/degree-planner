-- V2__add_course_offerings_and_prerequisite_groups.sql
-- Flyway migration 2: the terms in which each course is given, and "one of" prerequisites.
--
-- The model is the one of the Java code (domain.Course, domain.PrerequisiteGraph):
--   * a course is given in autumn, in spring, or in both;
--   * a course needs every one of its requirement groups, and one course of each group is enough. ALGO with the groups
--     {PROG2} and {MATH1, MATH2} needs PROG2, and MATH1 or MATH2. A plain prerequisite is a group of one course.
-- Existing data is kept: every course gets both terms (like new Course(code, name, credits) in Java), and every link of
-- the V1 table prerequisite becomes a group of one course; that table is then dropped.
-- Never edit this file once it has been applied: add V3__..., V4__... instead.


-- 1. Offering terms: one row per (course, term). -------------------------------------------------------------------

CREATE TABLE course_offering (
    course_code VARCHAR(20) COLLATE "C" NOT NULL REFERENCES course (code) ON DELETE CASCADE,
    term        VARCHAR(6)              NOT NULL,
    PRIMARY KEY (course_code, term),
    CONSTRAINT course_offering_known_term CHECK (term IN ('AUTUMN', 'SPRING'))
);

INSERT INTO course_offering (course_code, term)
SELECT course.code, terms.term
FROM course CROSS JOIN (VALUES ('AUTUMN'), ('SPRING')) AS terms (term);


-- 2. Requirement groups and their alternatives (options). --------------------------------------------------------

CREATE TABLE prerequisite_group (
    id          INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    course_code VARCHAR(20) COLLATE "C" NOT NULL REFERENCES course (code) ON DELETE CASCADE
);

CREATE INDEX prerequisite_group_by_course ON prerequisite_group (course_code);

-- Deleting a course removes it from every group it is an alternative of (ON DELETE CASCADE); the other alternatives
-- stay. A group left without any alternative is deleted by the trigger of section 4.
CREATE TABLE prerequisite_option (
    group_id    INTEGER                 NOT NULL REFERENCES prerequisite_group (id) ON DELETE CASCADE,
    option_code VARCHAR(20) COLLATE "C" NOT NULL REFERENCES course (code) ON DELETE CASCADE,
    PRIMARY KEY (group_id, option_code)
);

CREATE INDEX prerequisite_option_by_course ON prerequisite_option (option_code);


-- 3. Trigger: a course cannot be its own prerequisite. ------------------------------------------------------------
-- The course is in prerequisite_group and the alternative in prerequisite_option: a CHECK constraint only sees one
-- row of one table, so it cannot compare them. The trigger reads the group's course before every new option.

CREATE FUNCTION refuse_self_prerequisite() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.option_code = (SELECT course_code FROM prerequisite_group WHERE id = NEW.group_id) THEN
        RAISE EXCEPTION 'a course cannot be its own prerequisite: %', NEW.option_code
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER prerequisite_option_not_itself
    BEFORE INSERT OR UPDATE ON prerequisite_option
    FOR EACH ROW EXECUTE FUNCTION refuse_self_prerequisite();


-- 4. Trigger: a group whose last alternative was removed is deleted. ----------------------------------------------
-- Otherwise the course would require "one of nothing", a requirement no student can meet.

CREATE FUNCTION delete_empty_prerequisite_group() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    DELETE FROM prerequisite_group
    WHERE id = OLD.group_id
      AND NOT EXISTS (SELECT 1 FROM prerequisite_option WHERE group_id = OLD.group_id);
    RETURN NULL;
END;
$$;

CREATE TRIGGER prerequisite_group_not_empty
    AFTER DELETE ON prerequisite_option
    FOR EACH ROW EXECUTE FUNCTION delete_empty_prerequisite_group();


-- 5. Move the V1 links: each one becomes a group of one course. ---------------------------------------------------

DO $$
DECLARE
    link     RECORD;
    new_group_id INTEGER;
BEGIN
    FOR link IN SELECT course_code, prerequisite_code FROM prerequisite ORDER BY course_code, prerequisite_code LOOP
        INSERT INTO prerequisite_group (course_code) VALUES (link.course_code) RETURNING id INTO new_group_id;
        INSERT INTO prerequisite_option (group_id, option_code) VALUES (new_group_id, link.prerequisite_code);
    END LOOP;
END;
$$;

DROP TABLE prerequisite;
