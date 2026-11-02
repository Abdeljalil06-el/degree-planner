package com.degreeplanner;

public class Course {
    private String code;
    private String name;
    private int credits;

    public Course(String code, String name, int credits){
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
