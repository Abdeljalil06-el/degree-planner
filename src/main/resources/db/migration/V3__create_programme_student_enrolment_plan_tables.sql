-- V3__create_programme_student_enrolment_plan_tables.sql
-- Flyway migration 3: degree programmes, students, their enrolments, and the plans saved for them.
--
-- The rows match the Java records of the package domain: Programme, Student, Enrolment, StudentPlan.
-- Codes and numbers use the "C" collation, like course.code in V1, so the database sorts them like String.compareTo.
-- Never edit this file once it has been applied: add V4__... instead.


-- Programmes and their courses. ----------------------------------------------------------------------------------

CREATE TABLE programme (
    code VARCHAR(20) COLLATE "C" PRIMARY KEY,
    name VARCHAR(200)            NOT NULL
);

-- Deleting a programme deletes its list of courses, not the courses; deleting a course removes it from programmes.
CREATE TABLE programme_course (
    programme_code VARCHAR(20) COLLATE "C" NOT NULL REFERENCES programme (code) ON DELETE CASCADE,
    course_code    VARCHAR(20) COLLATE "C" NOT NULL REFERENCES course (code) ON DELETE CASCADE,
    PRIMARY KEY (programme_code, course_code)
);

CREATE INDEX programme_course_by_course ON programme_course (course_code);


-- Students. ------------------------------------------------------------------------------------------------------
-- A programme that students follow cannot be deleted (ON DELETE RESTRICT).

CREATE TABLE student (
    student_number VARCHAR(20) COLLATE "C" PRIMARY KEY,
    name           VARCHAR(200)            NOT NULL,
    programme_code VARCHAR(20) COLLATE "C" NOT NULL REFERENCES programme (code) ON DELETE RESTRICT,
    start_year     INTEGER                 NOT NULL,
    start_term     VARCHAR(6)              NOT NULL,
    CONSTRAINT student_known_start_term CHECK (start_term IN ('AUTUMN', 'SPRING')),
    CONSTRAINT student_plausible_start_year CHECK (start_year BETWEEN 1900 AND 2200)
);

CREATE INDEX student_by_programme ON student (programme_code);


-- Enrolments: one row per attempt of a student at a course, in one term. ----------------------------------------
-- year is the calendar year of the term: autumn 2026 is September to December 2026, spring 2027 February to June
-- 2027. A failed course can be taken again in a later term (another row). Deleting a student deletes their
-- enrolments; a course with enrolments cannot be deleted, so a student's results never disappear with it.

CREATE TABLE enrolment (
    student_number VARCHAR(20) COLLATE "C" NOT NULL REFERENCES student (student_number) ON DELETE CASCADE,
    course_code    VARCHAR(20) COLLATE "C" NOT NULL REFERENCES course (code) ON DELETE RESTRICT,
    year           INTEGER                 NOT NULL,
    term           VARCHAR(6)              NOT NULL,
    status         VARCHAR(11)             NOT NULL,
    PRIMARY KEY (student_number, course_code, year, term),
    CONSTRAINT enrolment_known_term CHECK (term IN ('AUTUMN', 'SPRING')),
    CONSTRAINT enrolment_known_status CHECK (status IN ('IN_PROGRESS', 'PASSED', 'FAILED')),
    CONSTRAINT enrolment_plausible_year CHECK (year BETWEEN 1900 AND 2200)
);

CREATE INDEX enrolment_by_course ON enrolment (course_code);

-- A course is passed at most once by a student. A partial unique index: only the rows with status PASSED count.
CREATE UNIQUE INDEX enrolment_passed_once ON enrolment (student_number, course_code) WHERE status = 'PASSED';


-- Saved plans. ---------------------------------------------------------------------------------------------------
-- A plan lists the courses of each semester, from a first term onwards; the term of semester n follows from
-- first_term (the terms alternate). semester_count keeps the empty semesters, when the student waits for a course
-- given in the other term. Deleting a student deletes their plans.

CREATE TABLE plan (
    id                       INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_number           VARCHAR(20) COLLATE "C"  NOT NULL REFERENCES student (student_number) ON DELETE CASCADE,
    created_at               TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    max_credits_per_semester INTEGER                  NOT NULL,
    first_year               INTEGER                  NOT NULL,
    first_term               VARCHAR(6)               NOT NULL,
    semester_count           INTEGER                  NOT NULL,
    CONSTRAINT plan_positive_credit_limit CHECK (max_credits_per_semester > 0),
    CONSTRAINT plan_known_first_term CHECK (first_term IN ('AUTUMN', 'SPRING')),
    CONSTRAINT plan_plausible_first_year CHECK (first_year BETWEEN 1900 AND 2200),
    CONSTRAINT plan_semester_count_not_negative CHECK (semester_count >= 0)
);

CREATE INDEX plan_by_student ON plan (student_number);

-- One row per planned course; position keeps the order of the courses inside a semester. A course appears at most
-- once in a plan. Deleting a course removes it from the saved plans (a plan can always be made again).
CREATE TABLE plan_course (
    plan_id         INTEGER                 NOT NULL REFERENCES plan (id) ON DELETE CASCADE,
    course_code     VARCHAR(20) COLLATE "C" NOT NULL REFERENCES course (code) ON DELETE CASCADE,
    semester_number INTEGER                 NOT NULL,
    position        INTEGER                 NOT NULL,
    PRIMARY KEY (plan_id, course_code),
    CONSTRAINT plan_course_one_place UNIQUE (plan_id, semester_number, position),
    CONSTRAINT plan_course_semester_from_1 CHECK (semester_number >= 1),
    CONSTRAINT plan_course_position_from_1 CHECK (position >= 1)
);

CREATE INDEX plan_course_by_course ON plan_course (course_code);
