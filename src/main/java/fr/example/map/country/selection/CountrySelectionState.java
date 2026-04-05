package fr.example.map.country.selection;

import fr.example.map.country.CountryData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CountrySelectionState {

    private final Map<String, CountryData> countries = new HashMap<>();

    private CountryData selected;
    private boolean confirmed;

    public CountrySelectionState(List<CountryData> list) {
        for (CountryData c : list) {
            countries.put(c.getId(), c);
        }
    }

    public CountryData getCountry(String id) {
        return countries.get(id);
    }

    public void select(CountryData country) {
        this.selected = country;
    }

    public CountryData getSelected() {
        return selected;
    }

    public void confirm() {
        confirmed = true;
    }

    public boolean isConfirmed() {
        return confirmed;
    }
}
