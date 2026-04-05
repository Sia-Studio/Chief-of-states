package fr.example.map.continent;

public final class ContinentData {

    private final String id;
    private final String name;
    private final String adjective;
    private final String color;

    public ContinentData(
            String id,
            String name,
            String adjective,
            String color
    ) {
        this.id = id;
        this.name = name;
        this.adjective = adjective;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAdjective() {
        return adjective;
    }

    public String getColor() {
        return color;
    }
}
