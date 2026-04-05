package fr.example.map.country.selection;

import fr.example.map.country.CountryData;

public final class CountrySelectionContext {

    private static CountryData hovered;
    private static CountryData selected;
    private static boolean confirmed;

    private CountrySelectionContext() {}

    public static void hover(CountryData c) {
        hovered = c;
    }

    public static void select(CountryData c) {
        selected = c;
    }

    public static CountryData getHovered() {
        return hovered;
    }

    public static CountryData getSelected() {
        return selected;
    }

    public static void confirm() {
        confirmed = true;
    }

    public static boolean isConfirmed() {
        return confirmed;
    }

    public static void reset() {
        hovered = null;
        selected = null;
        confirmed = false;
    }
}
