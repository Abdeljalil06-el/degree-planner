-- V1__create_course_tables.sql
-- Flyway migration 1: the two tables of the curriculum (docs/specifications.md, section 2.3). Step 7.
--
-- Flyway runs this file once per database and records it in the table flyway_schema_history. Never edit it after it
-- has been applied to a database: Flyway would refuse to start (checksum mismatch). Change the schema with a new file,
-- V2__<description>.sql, instead.
--
-- Codes use the "C" collation: PostgreSQL then compares and sorts them character by character, by character code,
-- exactly like String.compareTo in Java (specifications, section 6). With the server's default collation
-- (French_France.1252 here) ORDER BY would give 'algo' < 'DB' instead of 'DB' < 'algo', and the order would change
-- from one machine to another.
--
-- The constraints repeat the rules already checked in Java (Course constructor, PrerequisiteGraph): they are the last
-- guard against invalid data, whatever its origin (requirement NFR1). Cycles cannot be prevented here, because a cycle
-- spans several rows: PlannerService checks them with CycleDetector before inserting a link.

CREATE TABLE course (
    code    VARCHAR(20) COLLATE "C" PRIMARY KEY,
    name    VARCHAR(200)            NOT NULL,
    credits INTEGER                 NOT NULL,
    CONSTRAINT course_credits_positive CHECK (credits > 0)
);

-- One row is one link: (course_code, prerequisite_code) = ('PROG2', 'PROG1') means "PROG2 requires PROG1".
-- Deleting a course deletes every link that mentions it, on either side (ON DELETE CASCADE).
CREATE TABLE prerequisite (
    course_code       VARCHAR(20) COLLATE "C" NOT NULL REFERENCES course (code) ON DELETE CASCADE,
    prerequisite_code VARCHAR(20) COLLATE "C" NOT NULL REFERENCES course (code) ON DELETE CASCADE,
    PRIMARY KEY (course_code, prerequisite_code),
    CONSTRAINT prerequisite_not_itself CHECK (course_code <> prerequisite_code)
);
