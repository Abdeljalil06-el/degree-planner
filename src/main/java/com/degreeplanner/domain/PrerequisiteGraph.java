package com.degreeplanner.domain;

import java.util.*;

public class PrerequisiteGraph {
    private final Map<String,Set<String>> prerequisites = new HashMap<>(); // course -> what it requires
    private final Map<String,Set<String>> dependents    = new HashMap<>(); // course -> what it unlocks

    public void addCourse(String code){
        prerequisites.putIfAbsent(code, new HashSet<>());
        dependents.putIfAbsent(code, new HashSet<>());
    }

    public void addPrerequisite(String course, String prerequisite){
        requireKnown(course);
        requireKnown(prerequisite);
        if (course.equals(prerequisite)) {
            throw new IllegalArgumentException("a course cannot be its own prerequisite: " + course);
        }
        prerequisites.get(course).add(prerequisite);
        dependents.get(prerequisite).add(course);
    }

    public Set<String> getCourses(){
        return Collections.unmodifiableSet(prerequisites.keySet());
    }

    public Set<String> getPrerequisites(String course){
        requireKnown(course);
        return Collections.unmodifiableSet(prerequisites.get(course));
    }

    public Set<String> getDependents(String course){
        requireKnown(course);
        return Collections.unmodifiableSet(dependents.get(course));
    }

    private void requireKnown(String code){
        if (!prerequisites.containsKey(code)) {
            throw new IllegalArgumentException("unknown course: " + code);
        }
    }
}
