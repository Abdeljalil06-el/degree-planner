package com.degreeplanner.domain;

import java.util.*;

/**
 * The prerequisite graph. Step 14 adds "one of" groups: a course needs every one of its requirement groups, and
 * one course of each group is enough. A plain prerequisite is a group of one course.
 *
 * <p>Every course of every group is also an arrow of the graph ({@link #getPrerequisites}, {@link #getDependents}),
 * so cycle detection and the topological order see all the alternatives.
 */
public class PrerequisiteGraph {
    private final Map<String,Set<String>> prerequisites = new HashMap<>(); // course -> what it requires
    private final Map<String,Set<String>> dependents    = new HashMap<>(); // course -> what it unlocks
    private final Map<String,Set<Set<String>>> groups   = new HashMap<>(); // course -> its requirement groups

    public void addCourse(String code){
        prerequisites.putIfAbsent(code, new HashSet<>());
        dependents.putIfAbsent(code, new HashSet<>());
        groups.putIfAbsent(code, new HashSet<>());
    }

    public void addPrerequisite(String course, String prerequisite){
        requireKnown(course);
        requireKnown(prerequisite);
        if (course.equals(prerequisite)) {
            throw new IllegalArgumentException("a course cannot be its own prerequisite: " + course);
        }
        addGroup(course, Set.of(prerequisite));
    }

    /**
     * Records "course requires one of these alternatives". Adding the same group twice has no effect.
     *
     * @throws IllegalArgumentException if a course is unknown, if the group is empty, or if the course is one of
     *                                  its own alternatives; nothing is added then
     */
    public void addOneOf(String course, Set<String> alternatives){
        requireKnown(course);
        if (alternatives == null || alternatives.isEmpty()) {
            throw new IllegalArgumentException("a \"one of\" group needs at least one course: " + course);
        }
        for (String alternative : alternatives) {
            requireKnown(alternative);
            if (course.equals(alternative)) {
                throw new IllegalArgumentException("a course cannot be its own prerequisite: " + course);
            }
        }
        addGroup(course, Set.copyOf(alternatives));
    }

    public Set<String> getCourses(){
        return Collections.unmodifiableSet(prerequisites.keySet());
    }

    /** Every course this course may require: its plain prerequisites and every alternative of its groups. */
    public Set<String> getPrerequisites(String course){
        requireKnown(course);
        return Collections.unmodifiableSet(prerequisites.get(course));
    }

    public Set<String> getDependents(String course){
        requireKnown(course);
        return Collections.unmodifiableSet(dependents.get(course));
    }

    /**
     * The requirement groups of the course: it needs one course of each group. Read-only, and always in the same
     * order (each group sorted, then the groups compared course by course), so the algorithms are repeatable.
     */
    public List<Set<String>> getRequirementGroups(String course){
        requireKnown(course);
        List<List<String>> sorted = new ArrayList<>();
        for (Set<String> group : groups.get(course)) {
            sorted.add(new ArrayList<>(new TreeSet<>(group)));
        }
        sorted.sort(PrerequisiteGraph::compareGroups);
        List<Set<String>> result = new ArrayList<>();
        for (List<String> group : sorted) {
            result.add(Collections.unmodifiableSet(new TreeSet<>(group)));
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * A new graph with only the given courses, for example the courses of one programme. Each requirement group
     * keeps its alternatives among those courses; this graph is not changed. Step 18 of the build order.
     *
     * @throws IllegalArgumentException if a code is unknown, or if a requirement of a kept course has none of its
     *                                  alternatives among the given courses (it could never be met)
     */
    public PrerequisiteGraph restrictedTo(Set<String> codes){
        PrerequisiteGraph restricted = new PrerequisiteGraph();
        for (String code : new TreeSet<>(codes)) {
            requireKnown(code);
            restricted.addCourse(code);
        }
        for (String course : new TreeSet<>(codes)) {
            for (Set<String> group : getRequirementGroups(course)) {
                Set<String> kept = new TreeSet<>(group);
                kept.retainAll(codes);
                if (kept.isEmpty()) {
                    throw new IllegalArgumentException(course + " requires one of " + group
                            + ", and none of them is among the courses kept");
                }
                restricted.addGroup(course, Set.copyOf(kept));
            }
        }
        return restricted;
    }

    private void addGroup(String course, Set<String> group){
        groups.get(course).add(group);
        for (String prerequisite : group) {
            prerequisites.get(course).add(prerequisite);
            dependents.get(prerequisite).add(course);
        }
    }

    /** Course by course, like words in a dictionary: [A] < [A, B] < [B]. */
    private static int compareGroups(List<String> a, List<String> b){
        for (int i = 0; i < Math.min(a.size(), b.size()); i++) {
            int byCourse = a.get(i).compareTo(b.get(i));
            if (byCourse != 0) {
                return byCourse;
            }
        }
        return Integer.compare(a.size(), b.size());
    }

    private void requireKnown(String code){
        if (!prerequisites.containsKey(code)) {
            throw new IllegalArgumentException("unknown course: " + code);
        }
    }
}
