package com.degreeplanner.domain;

public class Course {
    private final String code;
    private final String name;
    private final int credits;

    public Course(String code, String name, int credits){
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code must not be blank");
        }
        if (credits <= 0) {
            throw new IllegalArgumentException("credits must be positive, but was " + credits);
        }
        this.code=code;
        this.name=name;
        this.credits=credits;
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
}
