package trendforge;

/**
 * Seeded linear congruential generator.
 * Replaces java.util.Random so the project uses zero java.util classes.
 * A fixed seed keeps output reproducible; the server can vary the seed per request.
 */
public final class Randomizer {
    private long state;

    public Randomizer(long seed) {
        this.state = seed;
    }

    public int nextInt(int bound) {
        state = state * 6364136223846793005L + 1442695040888963407L;
        long r = (state >>> 33) % bound;
        if (r < 0) r += bound;
        return (int) r;
    }

    public String pick(String[] options) {
        return options[nextInt(options.length)];
    }
}
