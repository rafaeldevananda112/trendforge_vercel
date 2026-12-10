package trendforge;

/** Viral place / location-visit trends (travel content). */
public class PlaceTrend extends Trend {

    public PlaceTrend(int id, String name, String platform, int popularity, int daysSinceViral, String country) {
        super(id, name, platform, popularity, daysSinceViral, country);
    }
    @Override
    public String describe() {
        return name + " is a location that went viral on " + platform
                + ". A single cinematic video of it blew up, and now everyone is copying that video's "
                + "structure: an establishing hook, a walk-up reveal, the money shot, and an outro with "
                + "pricing or directions. The format is 'cinematic walk-through with a payoff frame' and "
                + "it works because viewers save these videos for their own future trips.";
    }

    @Override
    public String[] copySteps() {
        return new String[] {
            "Search the top " + name + " videos and note their hook line - it is almost always a curiosity gap.",
            "Plan your shots around one payoff frame: the exact view or moment everyone comes to see.",
            "Film the approach (walking POV) before the reveal - the build-up sells the payoff.",
            "Hold the money shot steady for 2-3 seconds; shaky footage kills the cinematic feel.",
            "Add an outro card with location, price range and best visiting time - this drives saves.",
            "Caption it as a save-worthy guide, not just a 'look where I am' post."
        };
    }

    @Override
    public WordBank getVocabulary() {
        return new WordBank(
            new String[]{"walking POV with gimbal", "drone-style establishing pull-back", "doorway reveal frame",
                         "golden-hour wide shot", "slow push toward the view"},
            new String[]{"reveal on the beat drop", "cut from feet to skyline", "hold the money shot 3 seconds",
                         "speed-ramp the walk-up"},
            new String[]{"build up to one payoff frame", "film the approach first",
                         "add price + directions in the outro", "shoot at golden hour"},
            new String[]{"#travel", "#hiddengem", "#placestovisit", "#travelreels", "#wanderlust"}
        );
    }
}
