package model;

public class Equipment {
    private String name;
    private String type;
    private boolean available;

    public Equipment(String name, String type) {
        this.name = name;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public boolean isAvailable(){
        return false;
    }

}
