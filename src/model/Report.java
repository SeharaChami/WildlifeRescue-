package model;

public class Report {
    private Reporter reporter;
    private Animal animal;
    private int animalCount;
    private String location;
    private boolean immediateDanger;

    public Report(Reporter reporter, Animal animal, int animalCount, String location, boolean immediateDanger) {
        this.reporter = reporter;
        this.animal = animal;
        this.animalCount = animalCount;
        this.location = location;
        this.immediateDanger = immediateDanger;
    }

    public Reporter getReporter() {
        return reporter;
    }

    public Animal getAnimal() {
        return animal;
    }

    public int getAnimalCount() {
        return animalCount;
    }

    public String getLocation() {
        return location;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }
}
