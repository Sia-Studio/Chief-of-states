package fr.example.map.country.selection;

import fr.example.map.country.CountryData;

import java.util.List;

public interface CountrySelectionProvider {

    /**
     * Lance l'écran de sélection de pays
     * Retourne le pays sélectionné UNE FOIS CONFIRMÉ
     */
    CountryData select(List<CountryData> countries);
}
