package model;

import enums.AnimalCondition;

import java.util.ArrayList;

public class Bird extends Animal{
    public Bird(String id, String species, AnimalCondition condition) {
        super(id, species, condition);
    }

    @Override
    public ArrayList<String> getRequiredSkills() {
        return null;
    }

    @Override
    public int getRiskWeight() {
        return 0;
    }
}
