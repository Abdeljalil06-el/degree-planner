package com.degreeplanner.ui;

import com.degreeplanner.algorithm.DegreeAudit;
import com.degreeplanner.algorithm.Forecast;
import com.degreeplanner.algorithm.WhatIfScenario;
import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;
import com.degreeplanner.service.PlannerService;
import com.degreeplanner.service.ProgrammeService;
import com.degreeplanner.service.StudentService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Connects {@link StudentsView} to {@link StudentService}: lists the students, loads the audit and the forecast of the
 * selected one, runs the "what if" scenarios, records results and adds students. Every call runs through
 * {@link TaskRunner}.
 */
public class StudentsController {

    /** Size of the columns student.student_number and student.name (migration V3). */
    private static final int NUMBER_LENGTH = 20;
    private static final int NAME_LENGTH = 200;

    /** The list of students and the programmes a new student can follow. */
    private record Lists(List<Student> students, List<Programme> programmes) {
    }

    /** Everything shown about one student, read together on the background thread. */
    private record Record(Student student, DegreeAudit audit, List<Enrolment> results, Map<String, Course> courses,
                          Forecast forecast, String forecastProblem) {
    }

    private final StudentsView view;
    private final StudentService students;
    private final ProgrammeService programmes;
    private final PlannerService planner;
    private final TaskRunner tasks;

    public StudentsController(StudentsView view, StudentService students, ProgrammeService programmes,
                              PlannerService planner, TaskRunner tasks) {
        this.view = view;
        this.students = students;
        this.programmes = programmes;
        this.planner = planner;
        this.tasks = tasks;
    }

    /** Connects the controls and loads the list once. */
    public void initialize() {
        view.setOnStudentSelected(this::showSelected);
        view.setOnUpdate(this::showSelected);
        view.setOnWhatIf(this::runWhatIf);
        view.setOnRecordResult(this::recordResult);
        view.setOnAddStudent(this::addStudent);
        refresh();
    }

    /** Reloads the students and the programmes, then the selected student. */
    public void refresh() {
        tasks.run(() -> new Lists(students.findAllStudents(), programmes.findAll()), lists -> {
            view.showProgrammes(lists.programmes());
            view.showStudents(lists.students());
            showSelected();
        }, error -> showError("Students not loaded", error));
    }

    /** Loads and shows the audit, the forecast and the results of the selected student. */
    public void showSelected() {
        Optional<Student> selected = view.selectedStudent();
        if (selected.isEmpty()) {
            view.clearStudent();
            return;
        }
        int limit;
        try {
            limit = Inputs.wholeNumber(view.enteredCreditLimit(), "Credit limit");
        } catch (IllegalArgumentException e) {
            showError("No forecast", e);
            return;
        }
        Student student = selected.get();
        tasks.run(() -> load(student, limit), record -> view.showStudent(record.student(), record.audit(),
                record.results(), record.courses(), record.forecast(), record.forecastProblem()),
                error -> showError("Student not loaded", error));
    }

    /** Shows how the graduation term moves if the ticked courses are failed or postponed. */
    public void runWhatIf() {
        Optional<Student> selected = view.selectedStudent();
        if (selected.isEmpty()) {
            return;
        }
        WhatIfScenario scenario = new WhatIfScenario(view.failed(), view.postponed());
        if (scenario.failed().isEmpty() && scenario.postponed().isEmpty()) {
            Dialogs.showError("Nothing to compare", "Tick a course the student might fail or postpone first.");
            return;
        }
        int limit;
        try {
            limit = Inputs.wholeNumber(view.enteredCreditLimit(), "Credit limit");
        } catch (IllegalArgumentException e) {
            showError("No comparison", e);
            return;
        }
        String number = selected.get().number();
        tasks.run(() -> students.whatIf(number, limit, scenario), view::showWhatIf,
                error -> showError("No comparison", error));
    }

    /** Saves the result of the form for the selected student, then shows the updated audit. */
    public void recordResult() {
        Optional<Student> selected = view.selectedStudent();
        Optional<String> course = view.resultCourse();
        if (selected.isEmpty() || course.isEmpty()) {
            Dialogs.showError("Result not saved", "Select a student and a course first.");
            return;
        }
        Enrolment result;
        try {
            result = new Enrolment(selected.get().number(), course.get(), Inputs.wholeNumber(view.resultYear(), "Year"),
                    view.resultTerm(), view.resultStatus());
        } catch (IllegalArgumentException e) {
            showError("Result not saved", e);
            return;
        }
        tasks.run(() -> {
            students.recordEnrolment(result);
            return result;
        }, saved -> showSelected(), error -> showError("Result not saved", error));
    }

    /** Adds the student of the form, then selects them. */
    public void addStudent() {
        Student student;
        try {
            Programme programme = view.newProgramme().orElseThrow(
                    () -> new IllegalArgumentException("Create a programme in the Programmes tab first"));
            student = new Student(Inputs.requiredText(view.newNumber(), "Number", NUMBER_LENGTH),
                    Inputs.requiredText(view.newName(), "Name", NAME_LENGTH), programme.code(),
                    Inputs.wholeNumber(view.newStartYear(), "Start year"), view.newStartTerm());
        } catch (IllegalArgumentException e) {
            showError("Student not added", e);
            return;
        }
        tasks.run(() -> {
            students.saveStudent(student);
            return new Lists(students.findAllStudents(), programmes.findAll());
        }, lists -> {
            view.showStudents(lists.students());
            view.clearNewStudent();
            view.select(student.number());
        }, error -> showError("Student not added", error));
    }

    private Record load(Student student, int limit) {
        Map<String, Course> courses = new HashMap<>();
        planner.findAllCourses().forEach(course -> courses.put(course.getCode(), course));
        DegreeAudit audit = students.audit(student.number());
        Forecast forecast = null;
        String problem = "";
        if (!audit.isComplete()) {
            try {
                forecast = students.forecast(student.number(), limit);
            } catch (IllegalArgumentException | IllegalStateException e) {
                problem = ErrorMessages.of(e);   // for example a credit limit smaller than a course
            }
        }
        return new Record(student, audit, students.enrolmentsOf(student.number()), courses, forecast, problem);
    }

    private static void showError(String title, Throwable error) {
        Dialogs.showError(title, ErrorMessages.of(error));
    }
}
