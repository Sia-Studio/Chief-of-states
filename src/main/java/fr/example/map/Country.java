package fr.example.map;

import java.util.List;
import java.util.Map;

public class Country {

    private String id;
    private String hexa;
    private int capital;
    private String ruling_party;

    // Liste d'identifiants de personnages
    private List<String> characters;

    // Postes activés ("yes"/absent)
    private Map<String, String> roles;

    // ---- Getters & Setters ----

    public String getId() { return id; }
    public String getHexa() { return hexa; }
    public int getCapital() { return capital; }
    public String getRuling_party() { return ruling_party; }

    public void setId(String id) { this.id = id; }
    public void setHexa(String hexa) { this.hexa = hexa; }
    public void setCapital(int capital) { this.capital = capital; }
    public void setRuling_party(String ruling_party) { this.ruling_party = ruling_party; }

    public List<String> getCharacters() { return characters; }
    public void setCharacters(List<String> characters) { this.characters = characters; }

    public Map<String, String> getRoles() { return roles; }
    public void setRoles(Map<String, String> roles) { this.roles = roles; }
}
