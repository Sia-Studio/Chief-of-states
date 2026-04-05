// file: src/main/java/fr/example/game/StartupData.java
package fr.example.game;

import fr.example.map.State;
import fr.example.map.StateMapRenderer;
import fr.example.map.country.CountryData;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;

public final class StartupData {

    public List<CountryData> countryList;
    public Map<String, CountryData> countries;
    public Map<String, State> states;
    public Map<Integer, Integer> rgbToCanton;
    public Map<String, Integer> ownerColors;

    // ✅ nouveau
    public StateMapRenderer stateMapRenderer;
    public BufferedImage politicalMap;
}