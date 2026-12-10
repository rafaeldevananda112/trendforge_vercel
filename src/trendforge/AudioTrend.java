package trendforge;

/** Viral sound / audio trends (a lip-sync, voiceover or sound-driven format). */
public class AudioTrend extends Trend {

    public AudioTrend(int id, String name, String platform, int popularity, int daysSinceViral, String country) {
        super(id, name, platform, popularity, daysSinceViral, country);
    }
    @Override
    public String describe() {
        return name + " is a viral sound dominating " + platform
                + ". The audio is the trend: creators build visuals around one specific moment in the clip "
                + "(a lyric, a voice line, a beat switch) and sync an action or reveal to it. Videos using "
                + "the sound get grouped on its page, so riding the audio correctly puts your post in front "
                + "of everyone already watching that trend.";
    }

    @Override
    public String[] copySteps() {
        return new String[] {
            "Listen to " + name + " and mark the exact timestamp of the key moment (the lyric switch or drop).",
            "Design one visual action that lands exactly on that moment - a reveal, a costume change, a facial reaction.",
            "Match your cuts to the audio's natural rhythm; every cut should feel like part of the song.",
            "Keep dialogue out of the way of the sound; use captions instead of talking over it.",
            "Use the original audio (not a re-upload) so your video is counted on the sound's page.",
            "Reference the sound's recognisable moment in your caption so fans of the trend click instantly."
        };
    }

    @Override
    public WordBank getVocabulary() {
        return new WordBank(
            new String[]{"lip-sync close-up", "reaction cutaway on the lyric", "outfit-change transition on beat",
                         "static shot, audio does the work", "group reaction frame"},
            new String[]{"action synced to the lyric switch", "reveal exactly on the beat drop",
                         "cut on every snare hit", "freeze on the last word"},
            new String[]{"find the key timestamp first", "one action per audio moment",
                         "captions over talking", "always use the original audio"},
            new String[]{"#soundtrend", "#audiotrend", "#lipsync", "#fyp", "#viralsound"}
        );
    }
}
