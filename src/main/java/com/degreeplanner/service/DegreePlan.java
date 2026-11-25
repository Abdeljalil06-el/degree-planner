package com.degreeplanner.service;

import com.degreeplanner.algorithm.Semester;

import java.util.List;

/**
 * Everything the Plan screen shows, returned by {@link PlannerService#planDegree}.
 *
 * @param semesters    the plan built by {@code SemesterScheduler}
 * @param criticalPath the critical courses, highlighted in the UI
 * @param lowerBound   no plan can need fewer semesters than this; shown next to the plan
 */
public record DegreePlan(List<Semester> semesters, List<String> criticalPath, int lowerBound) {
}
