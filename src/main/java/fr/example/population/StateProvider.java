// file: src/main/java/fr/example/population/StateProvider.java
package fr.example.population;

import fr.example.map.State;

import java.util.Collection;

@FunctionalInterface
public interface StateProvider {
    Collection<State> getAllStates();
}
