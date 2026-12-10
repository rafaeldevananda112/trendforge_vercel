package trendforge;

/**
 * Generates random new trends so the feed can refresh with fresh content.
 * Combines name part banks per type with random platforms and countries.
 * All text is safe-for-work; loaded trends pass a name filter too
 * (see TrendRepository.isSafeName). Plain arrays only - no collections.
 */
public class TrendGenerator {

    private static final String[] PLATFORMS = {
        "TikTok", "TikTok", "TikTok",
        "Instagram", "Instagram",
        "YouTube Shorts",
        "Twitter/X", "Twitter/X"
    };

    private static final String[] COUNTRIES = {
        "Global", "Global", "Global", "Global", "Global",
        "United States", "Philippines", "Indonesia", "Japan", "South Korea",
        "United Kingdom", "Brazil", "Mexico", "India", "Vietnam",
        "Thailand", "Australia", "Canada", "France", "Germany",
        "Malaysia", "Singapore", "Taiwan", "Italy", "Spain"
    };

    private static final String[] DANCE_A = {
        "Runaway", "Midnight", "Static", "Cold Snap", "Golden", "Ripple",
        "Sugar", "Neon", "Turbo", "Butterfly", "Echo", "Velvet", "Frostbite",
        "Sunset", "Hyper", "Doodle", "Cherry", "Storm"
    };
    private static final String[] DANCE_B = {
        "Shuffle", "Two-Step", "Slide", "Drop Challenge", "Glide", "Bounce",
        "Footwork", "Spin", "Snap", "Pace", "Loop", "Skim", "Twirl"
    };
    private static final String[] MEME_A = {
        "Grimace", "NPC", "Skibidi", "Ohio", "Rizz", "Sigma",
        "Delulu", "Brainrot", "Fanum", "Mewing", "Aura",
        "Cringe", "Doom", "Pookie", "Bombastic", "Yeet",
        "Goofy", "Silly", "Cursed", "Chaotic"
    };
    private static final String[] MEME_B = {
        "Shake Revival", "Streamer Brainrot", "Tax Office POV", "Checklist Meme",
        "Screaming Meme", "Glow-Up Format", "Era Meme", "Starter Pack",
        "Timeline Meme", "Raid Format", "Panel Meme", "Core Meme",
        "Explained Meme", "Speedrun Meme", "Tier List", "Confession Meme"
    };
    private static final String[] PLACE_A = {
        "Hidden Rooftop", "Neon Alley", "Glass Floor", "Dawn Turquoise",
        "Secret Beach", "Mirror Lake", "Cliffside Infinity", "Bamboo Forest",
        "Underground Cafe", "Sky Lantern", "Frozen Waterfall", "Sunken Temple",
        "Cloud Bridge", "Velvet Desert", "Emerald Rice Terraces", "Mystic Hot Spring"
    };
    private static final String[] PLACE_B = {
        "Cafe Kyoto", "Night Market", "Skywalk Bali", "Lagoon",
        "Cove El Nido", "Pavilion Shanghai", "Trail Seoul", "Bay Santorini",
        "Garden Bangkok", "Falls Iceland", "Street Tokyo", "Cliffs Bali",
        "Village Hoi An", "Pier Cebu", "Ridge Da Lat", "Museum Paris"
    };
    private static final String[] AUDIO_A = {
        "Sped-up Lofi", "Corn Kid Remix", "Ominous Choir", "Song of the Wind",
        "Phonk Edit", "Hyperpop Mashup", "Slowed Reverb", "Retro Synthwave",
        "Viral Voiceover", "Gospel Drop", "Chip Tune", "Dnb Break",
        "Orchestral Rise", "Metal Squeak", "Anime Opening Edit", "City Pop Revival"
    };
    private static final String[] AUDIO_B = {
        "Girl Summer", "Sound", "Drop", "Aesthetic", "Beat Switch",
        "Trend Sound", "Loop", "Intro Edit", "Outro Sound", "Remix Era",
        "Season Sound", "Nightcore Cut", "Audio Trend", "Vocal Chop", "Bass Boost Edit"
    };

    /**
     * Place-name suffixes that imply a real location, mapped to their
     * country. Parallel plain arrays with a linear lookup - no collections.
     */
    private static final String[] PLACE_KEYS = {
        "Skywalk Bali", "Cliffs Bali", "Cafe Kyoto", "Street Tokyo",
        "Cove El Nido", "Pier Cebu", "Pavilion Shanghai", "Trail Seoul",
        "Bay Santorini", "Garden Bangkok", "Falls Iceland",
        "Village Hoi An", "Ridge Da Lat", "Museum Paris"
    };
    private static final String[] PLACE_COUNTRIES = {
        "Indonesia", "Indonesia", "Japan", "Japan",
        "Philippines", "Philippines", "China", "South Korea",
        "Greece", "Thailand", "Iceland",
        "Vietnam", "Vietnam", "France"
    };

    private final Randomizer rand;

    public TrendGenerator(long seed) {
        this.rand = new Randomizer(seed);
    }

    /** Country for a place-B suffix: the real location, or null when unmapped. */
    private String placeCountry(String placeB) {
        for (int i = 0; i < PLACE_KEYS.length; i++) {
            if (PLACE_KEYS[i].equals(placeB)) return PLACE_COUNTRIES[i];
        }
        return null;
    }

    /** Builds one random trend with the given id. */
    public Trend randomTrend(int id) {
        String platform = rand.pick(PLATFORMS);
        String country = rand.pick(COUNTRIES);
        int popularity = 55 + rand.nextInt(45);          // 55-99
        int days = rand.nextInt(10);                     // 0-9 days old (never near expiry)
        int type = rand.nextInt(4);
        switch (type) {
            case 0: return new DanceTrend(id, rand.pick(DANCE_A) + " " + rand.pick(DANCE_B),
                    platform, popularity, days, country);
            case 1: return new MemeTrend(id, rand.pick(MEME_A) + " " + rand.pick(MEME_B),
                    platform, popularity, days, country);
            case 2:
                // places carry their real location's country (or Global
                // when the video spread worldwide) so the card flag
                // always matches the place name
                String placeB = rand.pick(PLACE_B);
                String placeCountry = placeCountry(placeB);
                String placeTag = (placeCountry == null)
                        ? country                              // no location implied
                        : (rand.nextInt(2) == 0 ? placeCountry : "Global");
                return new PlaceTrend(id, rand.pick(PLACE_A) + " " + placeB,
                        platform, popularity, days, placeTag);
            default: return new AudioTrend(id, rand.pick(AUDIO_A) + " " + rand.pick(AUDIO_B),
                    platform, popularity, days, country);
        }
    }
}
