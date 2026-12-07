package verbalrecall;

import java.util.*;

/**
 * Embedded psychometric lexicon containing over 350 English words.
 * Groups targets by word length (3 to 8) and semantic categories for intrusion modeling.
 *
 * @author B Yeswanth Obul Reddy (Reg: 192425205)
 */
public final class WordBank {

    private static final Map<Integer, List<String>> WORDS_BY_LENGTH = new HashMap<>();
    private static final Map<String, List<String>> SEMANTIC_CATEGORIES = new LinkedHashMap<>();
    private static final Map<String, String> WORD_TO_CATEGORY = new HashMap<>();

    static {
        // 6 Semantic Categories x 6 Words
        addCategory("ANIMAL", List.of("TIGER", "ZEBRA", "MONKEY", "RABBIT", "DOLPHIN", "LEOPARD"));
        addCategory("FRUIT", List.of("APPLE", "BANANA", "ORANGE", "CHERRY", "GRAPES", "PAPAYA"));
        addCategory("TOOL", List.of("HAMMER", "WRENCH", "PLIERS", "CHISEL", "SICKLE", "MALLET"));
        addCategory("VEHICLE", List.of("TRUCK", "TRAIN", "ROCKET", "BICYCLE", "GLIDER", "SCOOTER"));
        addCategory("FURNITURE", List.of("TABLE", "CHAIR", "CLOSET", "DRAWER", "BENCH", "CRADLE"));
        addCategory("CLOTHING", List.of("SHIRT", "JACKET", "GLOVES", "SHORTS", "BLAZER", "SANDAL"));

        // General academic, tech, and common English lexicon (lengths 3 to 8)
        String[] generalLexicon = {
                // 3 letters
                "ACT", "AIR", "ANT", "ARM", "ART", "BAG", "BAR", "BAT", "BED", "BIT",
                "BOX", "BOY", "BUS", "CAT", "CUP", "DAY", "DOG", "EAR", "EGG", "EYE",
                "FAN", "FLY", "FOX", "HAT", "ICE", "KEY", "LEG", "MAP", "NET", "OAK",
                "PEN", "PET", "PIN", "PIE", "RAY", "RED", "ROW", "SEA", "SUN", "TEA",
                "TOY", "VAN", "WAR", "WAY", "WIN", "ZIP", "LAW", "RUN", "TOP", "NUT",

                // 4 letters
                "ATOM", "BIRD", "BLUE", "BOAT", "BOOK", "CAMP", "CITY", "COLD", "DARK", "DOOR",
                "FIRE", "FISH", "FLAG", "FOOD", "GOLD", "HEAD", "HERO", "HOME", "IRON", "KING",
                "LAKE", "LEAF", "LION", "MOON", "NEWS", "NODE", "PARK", "PATH", "RAIN", "RING",
                "ROAD", "ROCK", "ROSE", "SHIP", "SNOW", "STAR", "TIME", "TREE", "WIND", "WOOD",
                "CODE", "DATA", "HEAP", "HASH", "JAVA", "LOOP", "BYTE", "GRID", "LEAD", "PLAN",

                // 5 letters
                "ALERT", "BEACH", "BRAIN", "BREAD", "CHAIR", "CLOCK", "CLOUD", "DREAM", "EARTH", "FIELD",
                "FLAME", "FOCUS", "FORUM", "GLASS", "GRAIN", "GRASS", "HEART", "HOUSE", "LIGHT", "LOGIC",
                "MAGIC", "MONEY", "MUSIC", "NIGHT", "OCEAN", "PAPER", "PEACE", "PHONE", "PILOT", "PIVOT",
                "PLANT", "PLANE", "PRIDE", "QUEEN", "RADIO", "RIVER", "SCALE", "SHOCK", "SMART", "SPACE",
                "STACK", "STORM", "TIGER", "TRACK", "TRAIN", "WATER", "WHEEL", "WORLD", "YOUTH", "ZEBRA",

                // 6 letters
                "ACTION", "BANNER", "BRIDGE", "CANYON", "CASTLE", "CHANCE", "COPPER", "DESERT", "ENGINE", "FLIGHT",
                "FOREST", "GARDEN", "GENIUS", "HAMMER", "ISLAND", "JUNGLE", "KNIGHT", "LEADER", "MARKET", "MEMORY",
                "MIRROR", "NATION", "NATURE", "ORBIT", "PALACE", "PLANET", "PUZZLE", "REASON", "ROCKET", "SHADOW",
                "SILVER", "SPRING", "STREAM", "SUMMER", "TEMPLE", "TRAVEL", "VALLEY", "VECTOR", "VICTOR", "WINDOW",
                "WINTER", "WISDOM", "YELLOW", "ZEPHYR", "MODULE", "SCHEMA", "SERVER", "CLIENT", "ROUTER", "THREAD",

                // 7 letters
                "ACADEMY", "BALANCE", "BLOSSOM", "CAPTAIN", "CIRCUIT", "CLIMATE", "COMPASS", "CRYSTAL", "DYNAMIC", "ELEMENT",
                "EMERALD", "FACTORY", "FEATHER", "FREEDOM", "GATEWAY", "HARVEST", "HORIZON", "JOURNEY", "KINGDOM", "LANTERN",
                "MACHINE", "MIRACLE", "MYSTERY", "NETWORK", "OLYMPIC", "PASSAGE", "PIONEER", "PROGRAM", "PYRAMID", "RAINBOW",
                "SCHOLAR", "SPECTRUM", "STATION", "STORAGE", "SYMPHONY", "THUNDER", "TRIUMPH", "UNICORN", "VILLAGE", "WARRIOR",
                "COMPLEX", "RUNTIME", "POINTER", "PROCESS", "GATEWAY", "VARIABLE", "PACKAGE", "INTERFACE", "MONITOR", "PROJECT",

                // 8 letters
                "ALGORITHM", "ABSTRACT", "CALENDAR", "CHAMPION", "DATABASE", "DISCOVERY", "DOMINANT", "ELEPHANT", "EXPLORER", "FORTRESS",
                "FOUNTAIN", "HARDWARE", "INFINITY", "KEYBOARD", "MAJESTIC", "MOUNTAIN", "OBSERVER", "PLATFORM", "PROTOCOL", "SECURITY",
                "SOFTWARE", "SPLENDOR", "STRATEGY", "SURPRISE", "SYLPHOID", "TERMINAL", "TREASURE", "UNIVERSE", "VELOCITY", "WILDLIFE"
        };

        for (String w : generalLexicon) {
            addWordToLength(w.toUpperCase());
        }
    }

    private static void addCategory(String category, List<String> words) {
        SEMANTIC_CATEGORIES.put(category, words);
        for (String w : words) {
            WORD_TO_CATEGORY.put(w.toUpperCase(), category);
            addWordToLength(w.toUpperCase());
        }
    }

    private static void addWordToLength(String w) {
        WORDS_BY_LENGTH.computeIfAbsent(w.length(), k -> new ArrayList<>()).add(w);
    }

    public static List<String> wordsOfLength(int length) {
        return WORDS_BY_LENGTH.getOrDefault(length, Collections.emptyList());
    }

    public static Set<String> categories() {
        return SEMANTIC_CATEGORIES.keySet();
    }

    public static List<String> categoryWords(String category) {
        return SEMANTIC_CATEGORIES.getOrDefault(category, Collections.emptyList());
    }

    public static Optional<String> categoryOf(String word) {
        if (word == null) return Optional.empty();
        return Optional.ofNullable(WORD_TO_CATEGORY.get(word.trim().toUpperCase()));
    }

    public static void populateTrie(Trie trie) {
        for (List<String> list : WORDS_BY_LENGTH.values()) {
            for (String w : list) {
                trie.insert(w);
            }
        }
        for (List<String> list : SEMANTIC_CATEGORIES.values()) {
            for (String w : list) {
                trie.insert(w);
            }
        }
    }
}
