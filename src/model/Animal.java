package model;

import enums.AnimalCondition;

import java.util.ArrayList;

public abstract class Animal {
    protected String id;
    protected String species;
    protected AnimalCondition condition;

    public Animal(String id, String species, AnimalCondition condition) {
        this.id = id;
        this.species = species;
        this.condition = condition;
    }

    public String getSpecies() {
        return species;
    }

    public AnimalCondition getCondition() {
        return condition;
    }

    public abstract ArrayList<String> getRequiredSkills();
    public abstract int getRiskWeight();

}
