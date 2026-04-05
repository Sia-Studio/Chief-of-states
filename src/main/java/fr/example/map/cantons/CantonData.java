package fr.example.map.cantons;

public final class CantonData {

    private final int id;
    private final int r;
    private final int g;
    private final int b;
    private final String name;
    private final CantonType type;

    public CantonData(int id, int r, int g, int b, String name, CantonType type) {
        this.id = id;
        this.r = r;
        this.g = g;
        this.b = b;
        this.name = name == null ? "" : name;
        this.type = type == null ? CantonType.LAND : type;
    }

    public int getId() { return id; }
    public int getR() { return r; }
    public int getG() { return g; }
    public int getB() { return b; }
    public String getName() { return name; }
    public CantonType getType() { return type; }
    public boolean isOcean() { return type.isOcean(); }
}
