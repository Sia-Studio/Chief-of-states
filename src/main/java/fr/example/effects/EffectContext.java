package fr.example.effects;

import fr.example.game.World;
import fr.example.game.country.CountryRuntime;
import fr.example.game.politics.PoliticalStats;
import fr.example.map.State;

public final class EffectContext {

    private final World world;
    private final CountryRuntime country;
    private final State state;

    public EffectContext(
            World world,
            CountryRuntime country,
            State state
    ) {
        this.world = world;
        this.country = country;
        this.state = state;
    }

    public World getWorld() {
        return world;
    }

    public CountryRuntime getCountry() {
        return country;
    }

    public State getState() {
        return state;
    }

    public PoliticalStats getPoliticalStats() {
        return world.getPoliticalStats();
    }
}
