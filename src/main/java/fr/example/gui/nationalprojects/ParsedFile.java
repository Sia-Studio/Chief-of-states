package fr.example.gui.nationalprojects;

import java.util.ArrayList;
import java.util.List;

final class ParsedFile { // package-private (pas public)
    String allowedCountry;
    boolean defaultYes = false;
    final List<ProjectDef> projects = new ArrayList<>();
}