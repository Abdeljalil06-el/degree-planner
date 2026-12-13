-- bsc-computer-science.sql
-- A sample three-year programme for Degree Planner: a Bachelor of Science in Computer Science, 31 courses and 180
-- credits (30 per semester over six semesters), with courses given in one term only, "one of" prerequisites (one of
-- them with an alternative outside the programme), and two students at different points of their studies.
--
-- Load it into a database the application has already prepared (start the application once, so that its migrations
-- create the tables), for example:
--     psql -U degree_planner -h localhost -d degree_planner -f samples/bsc-computer-science.sql
-- It runs as one transaction and refuses to run twice: either everything is loaded, or nothing is.

BEGIN;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM programme WHERE code = 'BSC-CS') THEN
        RAISE EXCEPTION 'The sample programme BSC-CS is already in this database: nothing was changed.';
    END IF;
END;
$$;

-- Two helpers that exist only while this script runs (schema pg_temp).

-- A course and the terms it is given in: 'AUTUMN', 'SPRING' or 'BOTH'.
CREATE FUNCTION pg_temp.add_course(p_code text, p_name text, p_credits integer, p_given_in text) RETURNS void
LANGUAGE sql AS $$
    INSERT INTO course (code, name, credits) VALUES (p_code, p_name, p_credits);
    INSERT INTO course_offering (course_code, term)
    SELECT p_code, terms.term FROM (VALUES ('AUTUMN'), ('SPRING')) AS terms (term)
    WHERE p_given_in = 'BOTH' OR p_given_in = terms.term;
$$;

-- One requirement of a course: one of the alternatives is enough; a single alternative is a plain prerequisite.
CREATE FUNCTION pg_temp.requires(p_course text, VARIADIC p_alternatives text[]) RETURNS void
LANGUAGE sql AS $$
    WITH new_group AS (INSERT INTO prerequisite_group (course_code) VALUES (p_course) RETURNING id)
    INSERT INTO prerequisite_option (group_id, option_code)
    SELECT new_group.id, alternative FROM new_group, unnest(p_alternatives) AS alternative;
$$;


-- Courses --------------------------------------------------------------------------------------------------------

-- First year
SELECT pg_temp.add_course('CS101',   'Introduction to Programming',      6, 'AUTUMN');
SELECT pg_temp.add_course('CS110',   'Computer Systems',                 6, 'AUTUMN');
SELECT pg_temp.add_course('MATH101', 'Calculus I',                       6, 'BOTH');
SELECT pg_temp.add_course('MATH110', 'Discrete Mathematics',             6, 'AUTUMN');
SELECT pg_temp.add_course('ENG101',  'Academic English',                 3, 'BOTH');
SELECT pg_temp.add_course('HUM101',  'Ethics and Society',               3, 'BOTH');
SELECT pg_temp.add_course('CS102',   'Object-Oriented Programming',      6, 'SPRING');
SELECT pg_temp.add_course('CS120',   'Data Structures',                  6, 'SPRING');
SELECT pg_temp.add_course('MATH102', 'Calculus II',                      6, 'SPRING');
SELECT pg_temp.add_course('MATH120', 'Linear Algebra',                   6, 'BOTH');
SELECT pg_temp.add_course('ENG102',  'Technical Writing',                3, 'BOTH');
SELECT pg_temp.add_course('COM101',  'Communication Skills',             3, 'BOTH');

-- Second year
SELECT pg_temp.add_course('CS201',   'Algorithms',                       6, 'AUTUMN');
SELECT pg_temp.add_course('CS210',   'Databases',                        6, 'BOTH');
SELECT pg_temp.add_course('CS220',   'Operating Systems',                6, 'AUTUMN');
SELECT pg_temp.add_course('CS230',   'Software Engineering',             6, 'AUTUMN');
SELECT pg_temp.add_course('STAT201', 'Probability and Statistics',       6, 'AUTUMN');
SELECT pg_temp.add_course('CS240',   'Computer Networks',                6, 'SPRING');
SELECT pg_temp.add_course('CS250',   'Theory of Computation',            6, 'SPRING');
SELECT pg_temp.add_course('CS260',   'Web Development',                  6, 'BOTH');
SELECT pg_temp.add_course('CS270',   'Human-Computer Interaction',       6, 'BOTH');
SELECT pg_temp.add_course('MATH201', 'Numerical Methods',                6, 'SPRING');

-- Third year
SELECT pg_temp.add_course('CS301',   'Machine Learning',                 6, 'AUTUMN');
SELECT pg_temp.add_course('CS310',   'Distributed Systems',              6, 'AUTUMN');
SELECT pg_temp.add_course('CS320',   'Computer Security',                6, 'AUTUMN');
SELECT pg_temp.add_course('CS330',   'Compilers',                        6, 'AUTUMN');
SELECT pg_temp.add_course('CS340',   'Project Management',               6, 'BOTH');
SELECT pg_temp.add_course('CS350',   'Cloud Computing',                  6, 'SPRING');
SELECT pg_temp.add_course('CS360',   'Artificial Intelligence',          6, 'SPRING');
SELECT pg_temp.add_course('CS380',   'Mobile Development',               6, 'BOTH');
SELECT pg_temp.add_course('CS390',   'Capstone Project',                12, 'SPRING');

-- In the catalogue, not in the programme: one alternative of a "one of" requirement.
SELECT pg_temp.add_course('PHYS101', 'Physics I',                        6, 'AUTUMN');


-- Requirements ---------------------------------------------------------------------------------------------------

SELECT pg_temp.requires('CS102',   'CS101');
SELECT pg_temp.requires('CS120',   'CS101');
SELECT pg_temp.requires('CS120',   'MATH110');
SELECT pg_temp.requires('MATH102', 'MATH101');
SELECT pg_temp.requires('MATH120', 'MATH101');
SELECT pg_temp.requires('ENG102',  'ENG101');

SELECT pg_temp.requires('CS201',   'CS120');
SELECT pg_temp.requires('CS210',   'CS102');
SELECT pg_temp.requires('CS220',   'CS110');
SELECT pg_temp.requires('CS220',   'CS120');
SELECT pg_temp.requires('CS230',   'CS102');
SELECT pg_temp.requires('STAT201', 'MATH102');
SELECT pg_temp.requires('CS240',   'CS220');
SELECT pg_temp.requires('CS250',   'CS201');
SELECT pg_temp.requires('CS250',   'MATH110');
SELECT pg_temp.requires('CS260',   'CS210');
SELECT pg_temp.requires('CS270',   'CS230');
SELECT pg_temp.requires('MATH201', 'MATH120');
SELECT pg_temp.requires('MATH201', 'MATH102', 'PHYS101');        -- Calculus II or Physics I

SELECT pg_temp.requires('CS301',   'MATH120');
SELECT pg_temp.requires('CS301',   'STAT201', 'MATH201');        -- one course of statistics or numerics
SELECT pg_temp.requires('CS310',   'CS220');
SELECT pg_temp.requires('CS310',   'CS240');
SELECT pg_temp.requires('CS320',   'CS240');
SELECT pg_temp.requires('CS330',   'CS201');
SELECT pg_temp.requires('CS330',   'CS250');
SELECT pg_temp.requires('CS340',   'CS230');
SELECT pg_temp.requires('CS350',   'CS310');
SELECT pg_temp.requires('CS360',   'CS201');
SELECT pg_temp.requires('CS360',   'CS301', 'CS250');            -- Machine Learning or Theory of Computation
SELECT pg_temp.requires('CS380',   'CS260');
SELECT pg_temp.requires('CS390',   'CS340');
SELECT pg_temp.requires('CS390',   'CS260');
SELECT pg_temp.requires('CS390',   'CS301', 'CS310');            -- Machine Learning or Distributed Systems


-- The programme: every course of the catalogue except Physics I ------------------------------------------------

INSERT INTO programme (code, name) VALUES ('BSC-CS', 'Bachelor of Science in Computer Science');
INSERT INTO programme_course (programme_code, course_code)
SELECT 'BSC-CS', code FROM course WHERE code IN (
    'CS101', 'CS110', 'MATH101', 'MATH110', 'ENG101', 'HUM101', 'CS102', 'CS120', 'MATH102', 'MATH120', 'ENG102',
    'COM101', 'CS201', 'CS210', 'CS220', 'CS230', 'STAT201', 'CS240', 'CS250', 'CS260', 'CS270', 'MATH201', 'CS301',
    'CS310', 'CS320', 'CS330', 'CS340', 'CS350', 'CS360', 'CS380', 'CS390');


-- Students -------------------------------------------------------------------------------------------------------

-- Yasmine started in autumn 2025: her first year is done, except Calculus II, failed in spring 2026; her third
-- semester is in progress.
INSERT INTO student (student_number, name, programme_code, start_year, start_term)
VALUES ('S2025014', 'Yasmine Benali', 'BSC-CS', 2025, 'AUTUMN');
INSERT INTO enrolment (student_number, course_code, year, term, status) VALUES
    ('S2025014', 'CS101',   2025, 'AUTUMN', 'PASSED'),
    ('S2025014', 'CS110',   2025, 'AUTUMN', 'PASSED'),
    ('S2025014', 'MATH101', 2025, 'AUTUMN', 'PASSED'),
    ('S2025014', 'MATH110', 2025, 'AUTUMN', 'PASSED'),
    ('S2025014', 'ENG101',  2025, 'AUTUMN', 'PASSED'),
    ('S2025014', 'HUM101',  2025, 'AUTUMN', 'PASSED'),
    ('S2025014', 'CS102',   2026, 'SPRING', 'PASSED'),
    ('S2025014', 'CS120',   2026, 'SPRING', 'PASSED'),
    ('S2025014', 'MATH102', 2026, 'SPRING', 'FAILED'),
    ('S2025014', 'MATH120', 2026, 'SPRING', 'PASSED'),
    ('S2025014', 'ENG102',  2026, 'SPRING', 'PASSED'),
    ('S2025014', 'COM101',  2026, 'SPRING', 'PASSED'),
    ('S2025014', 'CS201',   2026, 'AUTUMN', 'IN_PROGRESS'),
    ('S2025014', 'CS210',   2026, 'AUTUMN', 'IN_PROGRESS'),
    ('S2025014', 'CS220',   2026, 'AUTUMN', 'IN_PROGRESS'),
    ('S2025014', 'CS230',   2026, 'AUTUMN', 'IN_PROGRESS');

-- Omar started in autumn 2026: his first semester is in progress.
INSERT INTO student (student_number, name, programme_code, start_year, start_term)
VALUES ('S2026031', 'Omar Haddad', 'BSC-CS', 2026, 'AUTUMN');
INSERT INTO enrolment (student_number, course_code, year, term, status) VALUES
    ('S2026031', 'CS101',   2026, 'AUTUMN', 'IN_PROGRESS'),
    ('S2026031', 'CS110',   2026, 'AUTUMN', 'IN_PROGRESS'),
    ('S2026031', 'MATH101', 2026, 'AUTUMN', 'IN_PROGRESS'),
    ('S2026031', 'MATH110', 2026, 'AUTUMN', 'IN_PROGRESS'),
    ('S2026031', 'ENG101',  2026, 'AUTUMN', 'IN_PROGRESS'),
    ('S2026031', 'HUM101',  2026, 'AUTUMN', 'IN_PROGRESS');

COMMIT;
