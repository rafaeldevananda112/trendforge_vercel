package trendforge;

/** Viral meme / brainrot format trends (Instagram Reels style). */
public class MemeTrend extends Trend {

    public MemeTrend(int id, String name, String platform, int popularity, int daysSinceViral, String country) {
        super(id, name, platform, popularity, daysSinceViral, country);
    }
    @Override
    public String describe() {
        return name + " is a meme format blowing up on " + platform
                + ". It is built on a repeatable template: a setup line, an unexpected punchline, and a "
                + "sound or caption style everyone recognises instantly. The format survives because each "
                + "creator swaps in their own subject while keeping the exact same structure, so viewers "
                + "get the joke payoff before it even lands.";
    }

    @Override
    public String[] copySteps() {
        return new String[] {
            "Watch 5-8 of the top " + name + " posts and write down the exact structure: setup, twist, payoff.",
            "Keep the structure identical but swap the subject to your own niche (school, work, pets, food).",
            "Write the punchline first, then engineer the setup backwards so it points at that payoff.",
            "Recreate the visual template: same text position, same filter style, same energy as the originals.",
            "Keep it under 15 seconds - brainrot dies the moment it drags.",
            "Post at peak scroll hours and reply to early comments to feed the algorithm."
        };
    }

    @Override
    public WordBank getVocabulary() {
        return new WordBank(
            new String[]{"bold caption center-screen", "split-screen top/bottom", "zoom-on-punchline",
                         "freeze + red circle", "raw handheld POV"},
            new String[]{"deadpan delivery of the twist", "cut before the laugh", "text reveal on beat",
                         "record-scratch freeze frame"},
            new String[]{"write the punchline first", "keep the template, swap the subject",
                         "study 5 top posts before writing", "under 15 seconds always"},
            new String[]{"#meme", "#brainrot", "#reels", "#relatable", "#fyp"}
        );
    }
}
