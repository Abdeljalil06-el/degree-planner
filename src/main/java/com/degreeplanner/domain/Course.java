package com.degreeplanner.domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public class Course {
    private final String code;
    private final String name;
    private final int credits;
    private final Set<Term> offeredIn;   // step 14: the terms in which the course is given

    /** A course given in both terms. */
    public Course(String code, String name, int credits){
        this(code, name, credits, EnumSet.allOf(Term.class));
    }

    /**
     * @param offeredIn the terms in which the course is given: at least one. The set is copied, so changing it
     *                  afterwards does not change the course.
     */
    public Course(String code, String name, int credits, Set<Term> offeredIn){
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code must not be blank");
        }
        if (credits <= 0) {
            throw new IllegalArgumentException("credits must be positive, but was " + credits);
        }
        if (offeredIn == null || offeredIn.isEmpty()) {
            throw new IllegalArgumentException("a course must be given in at least one term: " + code);
        }
        this.code=code;
        this.name=name;
        this.credits=credits;
        this.offeredIn=Collections.unmodifiableSet(EnumSet.copyOf(offeredIn));
    }

    public String getCode(){
        return code;
    }

    public String getName(){
        return name;
    }

    public int getCredits(){
        return credits;
    }

    /** The terms in which the course is given; read-only. */
    public Set<Term> getOfferedIn(){
        return offeredIn;
    }

    public boolean isOfferedIn(Term term){
        return offeredIn.contains(term);
    }
}
