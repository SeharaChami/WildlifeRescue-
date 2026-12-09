package model;

public class Reporter extends Person{
    public Reporter(String id, String name, String contact) {
        super(id, name, contact);
    }

    @Override
    public String getRole() {
        return null;
    }
}
