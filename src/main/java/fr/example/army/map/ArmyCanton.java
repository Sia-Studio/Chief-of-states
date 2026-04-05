package fr.example.army.map;

import java.util.HashSet;
import java.util.Set;

public class ArmyCanton {

    private final int id;
    private String owner;
    private final Set<Integer> neighbors = new HashSet<>();

    public ArmyCanton(int id) {
        this.id = id;
        this.owner = "NEUTRAL";
    }

    public int getId() {
        return id;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public Set<Integer> getNeighbors() {
        return neighbors;
    }

    public void addNeighbor(int neighborId) {
        if (neighborId != id) {
            neighbors.add(neighborId);
        }
    }
}
