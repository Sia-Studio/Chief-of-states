package fr.example.decisions;

public final class DecisionRuntime {

    private int cooldownRemaining;
    private boolean taken;

    public boolean isAvailable() {
        return !taken && cooldownRemaining <= 0;
    }

    public void onTaken(int cooldown) {
        this.taken = true;
        this.cooldownRemaining = cooldown;
    }

    public void tickDay() {
        if (cooldownRemaining > 0) cooldownRemaining--;
    }
}

