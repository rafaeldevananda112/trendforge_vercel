package trendforge;

/**
 * The offline "AI" engine. Composes guides, idea concepts, full shot-by-shot
 * scripts and quick rundowns by combining per-trend-type vocabularies with
 * template banks using the seeded Randomizer. Pure template/rule based
 * generation - deterministic per seed, varied across seeds, never fails.
 */
public class AIEngine {

    private static final String[] TITLE_PREFIXES = {
        "The", "One-Take", "Slightly Cursed", "POV:", "Glowing Up with", "No-Budget"
    };
    private static final String[] TITLE_NOUNS = {
        "Remix", "Comeback", "Speedrun", "Tier List Edition", "Duet Bait", "Starter Pack"
    };
    private static final String[] HOOKS = {
        "Nobody told me %NAME% would be this hard",
        "I tried %NAME% so you don't have to",
        "Day 1 of learning %NAME% until it goes viral",
        "This is what %NAME% looks like when you actually commit",
        "The %NAME% format but for people with zero rhythm",
        "Watch me fail %NAME% in the most entertaining way"
    };
    private static final String[] TWISTS = {
        "swap the subject to your own niche (school, work, gym, pets)",
        "do it in one take with zero cuts to flex the authenticity angle",
        "reverse it: start with the payoff, then show the setup",
        "add a fake-out - viewer thinks it's the normal version, then it derails",
        "layer a text overlay countdown so viewers stay for the last beat",
        "get one friend to photobomb the final shot for a second punchline"
    };
    private static final String[] DIFFICULTIES = {"Easy", "Medium", "Hard"};
    private static final String[] CTAS = {
        "Follow for part 2 - this format works as a series.",
        "Comment your version and I'll duet the best one.",
        "Save this so you remember the format when you film tonight.",
        "Share with the friend who would ruin this trend."
    };
    private static final String[] CAPTION_PREFIXES = {
        "tried it so you don't have to", "day one of the challenge",
        "the format works every time", "this is your sign to film it"
    };

    /** Generates 3 idea concepts for the given trend. */
    public ContentIdea[] generateIdeas(Trend trend, long seed) {
        Randomizer rand = new Randomizer(seed);
        ContentIdea[] ideas = new ContentIdea[3];
        for (int i = 0; i < 3; i++) {
            String title = rand.pick(TITLE_PREFIXES) + " " + shortName(trend) + " "
                    + rand.pick(TITLE_NOUNS);
            String hook = replaceName(rand.pick(HOOKS), trend);
            String twist = rand.pick(TWISTS);
            String difficulty = DIFFICULTIES[rand.nextInt(DIFFICULTIES.length)];
            // ReelIdea for Instagram, VideoIdea for TikTok / Shorts (polymorphism)
            if (trend.getPlatform().equals("Instagram")) {
                ideas[i] = new ReelIdea(trend, title, hook, twist, difficulty);
            } else {
                ideas[i] = new VideoIdea(trend, title, hook, twist, difficulty);
            }
        }
        return ideas;
    }
    /**
     * Turns the user's own idea into a full AI concept that FOLLOWS what
     * they described. Their text drives the hook, the twist and the whole
     * framing - the AI adds structure around their intent instead of
     * replacing it. Plain string work only - no collections.
     */
    public ContentIdea refineUserIdea(Trend trend, String userIdea, long seed)
            throws InvalidUserIdeaException {
        String cleaned = userIdea == null ? "" : userIdea.trim();
        cleaned = cleaned.replaceAll("\s+", " ");
        if (cleaned.length() < 10) {
            throw new InvalidUserIdeaException(
                "Your idea needs at least 10 characters so the AI has something to work with.");
        }
        if (!TrendRepository.isSafeName(cleaned)) {
            throw new InvalidUserIdeaException(
                "Please keep your idea safe for work - the AI cannot build around that.");
        }
        Randomizer rand = new Randomizer(seed);
        String category = trend.getCategory().toLowerCase();

        // pull the key phrase: the most meaningful words from their idea
        String key = keyPhrase(cleaned);

        // a hook built FROM their idea, not from a random template
        String hook = rand.pick(new String[] {
            "POV: " + key + " (but it goes " + category + "-mode)",
            "I asked for " + key + " and the internet said yes",
            "Nobody: ... me: " + key,
            "how " + key + " turned into a whole " + category + " thing",
            "watch " + key + " become the next big format"
        });

        // the twist KEEPS their idea and adds the trend-format glue
        String twist = "your idea stays the core - " + cleaned
                + " - packaged in the " + category + " format with this "
                + "AI spin: " + rand.pick(TWISTS);

        String title = "Your Concept: " + key
                + " x " + trend.getCategory() + " Edition";

        if (trend.getPlatform().equals("Instagram")) {
            return new ReelIdea(trend, title, hook, twist, "Medium");
        }
        return new VideoIdea(trend, title, hook, twist, "Medium");
    }

    /**
     * Extracts the most meaningful 2-6 words from the user's idea:
     * drops filler words, keeps the content words. Plain arrays only.
     */
    private String keyPhrase(String idea) {
        String[] filler = {
            "the", "a", "an", "i", "my", "me", "we", "our", "you", "your",
            "to", "of", "in", "on", "at", "for", "with", "and", "or", "but",
            "is", "am", "are", "was", "be", "will", "would", "could", "do",
            "does", "it", "its", "this", "that", "these", "those", "as",
            "like", "want", "wants", "do", "make", "makes", "get", "gets",
            "going", "gonna", "try", "trying", "so", "very", "just", "some",
            "about", "into", "out", "up", "down", "then", "than", "when",
            "what", "how", "who", "why", "where", "if", "not", "no", "yes"
        };
        String[] words = idea.toLowerCase().split(" ");
        StringBuilder keep = new StringBuilder();
        int kept = 0;
        for (int i = 0; i < words.length && kept < 6; i++) {
            String w = words[i].replaceAll("[^a-z0-9']", "");
            if (w.length() < 2) continue;
            boolean isFiller = false;
            for (int j = 0; j < filler.length; j++) {
                if (filler[j].equals(w)) { isFiller = true; break; }
            }
            if (!isFiller) {
                if (kept > 0) keep.append(" ");
                keep.append(w);
                kept++;
            }
        }
        if (kept == 0) return idea.substring(0, Math.min(30, idea.length()));
        String s = keep.toString();
        return s.length() > 40 ? s.substring(0, 40) : s;
    }

    /**
     * Full "auto-edit" script: 6 shots with timecodes, descriptions,
     * transition notes, sound, caption and hashtags.
     */
    public String generateScript(Trend trend, ContentIdea idea, long seed) {
        Randomizer rand = new Randomizer(seed);
        WordBank vocab = trend.getVocabulary();

        StringBuilder sb = new StringBuilder();
        sb.append("AUTO-EDIT SCRIPT: ").append(idea.getTitle()).append("\n");
        sb.append("Trend: ").append(trend.getName())
          .append(" (").append(trend.getPlatform()).append(", ")
          .append(trend.getCategory()).append(")\n");
        sb.append("Estimated duration: ").append(idea.estimatedDuration()).append("\n");
        sb.append("Difficulty: ").append(idea.getDifficulty()).append("\n\n");
        sb.append("HOOK (first 2 seconds): ").append(idea.getHook()).append("\n\n");
        sb.append("SHOT LIST\n");

        int t = 0;
        for (int i = 0; i < 6; i++) {
            int dur = 2 + rand.nextInt(4); // 2-5 seconds per shot
            int end = t + dur;
            String shot = vocab.getShots()[rand.nextInt(vocab.getShots().length)];
            String transition = "";
            if (i < 5) transition = vocab.getTransitions()[rand.nextInt(vocab.getTransitions().length)];
            sb.append(String.format("  [%02d-%02ds] Shot %d (%s): ", t, end, i + 1, shot));
            sb.append(describeShot(i, trend, idea));
            if (i < 5) sb.append(" -- cut: ").append(transition);
            sb.append("\n");
            t = end;
        }

        sb.append("\nTWIST: ").append(idea.getTwist()).append("\n");
        sb.append("SOUND: use the original ").append(trend.getName())
          .append(" audio so the video lands on the trend's sound page.\n");
        sb.append("CAPTION: \"").append(rand.pick(CAPTION_PREFIXES))
          .append(" ").append(trend.getName()).append("\"\n");
        sb.append("CTA: ").append(rand.pick(CTAS)).append("\n");
        sb.append("HASHTAGS: ");
        String[] tags = vocab.getHashtags();
        for (int i = 0; i < tags.length; i++) {
            if (i > 0) sb.append(" ");
            sb.append(tags[i]);
        }
        sb.append("\n\nPOSTING TIPS\n");
        String[] tips = vocab.getTips();
        for (int i = 0; i < tips.length; i++) {
            sb.append("  - ").append(tips[i]).append("\n");
        }
        return sb.toString();
    }

    /** Quick rundown: bullet summary of how the video should turn out. */
    public String generateRundown(Trend trend, ContentIdea idea, long seed) {
        Randomizer rand = new Randomizer(seed);
        WordBank vocab = trend.getVocabulary();
        StringBuilder sb = new StringBuilder();
        sb.append("QUICK RUNDOWN: ").append(idea.getTitle()).append("\n\n");
        sb.append("- What it is: ").append(firstSentence(trend.describe())).append("\n");
        sb.append("- Structure: ").append(idea.structure()).append("\n");
        sb.append("- Length: ").append(idea.estimatedDuration()).append("\n");
        sb.append("- Key shot: ").append(rand.pick(vocab.getShots())).append("\n");
        sb.append("- Key transition: ").append(rand.pick(vocab.getTransitions())).append("\n");
        sb.append("- Hook: ").append(idea.getHook()).append("\n");
        sb.append("- Twist: ").append(idea.getTwist()).append("\n");
        sb.append("- Must-do: ").append(vocab.getTips()[0]).append("\n");
        sb.append("- CTA: ").append(rand.pick(CTAS)).append("\n");
        return sb.toString();
    }

    /**
     * Shot descriptions. When the idea came from the user (title starts
     * with "Your Concept:"), their key phrase is woven through the
     * middle shots so the video visibly follows their idea.
     */
    private String describeShot(int i, Trend trend, ContentIdea idea) {
        boolean isUserIdea = idea.getTitle().startsWith("Your Concept:");
        String key = isUserIdea ? keyPhrase(idea.getTwist()) : "";
        switch (i) {
            case 0: return "open on the hook - " + idea.getHook().toLowerCase();
            case 1: return isUserIdea
                    ? "set the scene for " + key + ", subject centered"
                    : "establish the " + trend.getCategory().toLowerCase() + " setup, subject centered";
            case 2: return isUserIdea
                    ? "build " + key + " beat by beat, pacing quickens"
                    : "build-up beat, quick pacing, energy rising";
            case 3: return "THE MOMENT - " + idea.getTwist();
            case 4: return isUserIdea
                    ? "payoff: " + key + " lands, hold the reaction one full second"
                    : "reaction/payoff, let it breathe for one full second";
            default: return "loop-friendly end frame that flows back into the first shot";
        }
    }
    private String replaceName(String template, Trend trend) {
        return template.replace("%NAME%", trend.getName());
    }

    private String shortName(Trend trend) {
        String n = trend.getName();
        if (n.length() <= 18) return n;
        return n.substring(0, 15) + "...";
    }

    private String firstSentence(String s) {
        int dot = s.indexOf('.');
        if (dot < 0 || dot >= s.length() - 1) return s;
        return s.substring(0, dot + 1);
    }
}
