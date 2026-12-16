package lu.ckbot;

import java.util.List;
import java.util.Map;

public class SportTypeMapper {
    private static final Map<String, List<Integer>> SPORT_IDS = Map.of(
            "tennis", List.of(1),
            "badminton", List.of(2),
            "squash", List.of(3),
            "padel", List.of(4, 9) // Covered and indoor courts share the existing subscription.
    );

    public static List<Integer> sportIds(String sport) {
        var ids = SPORT_IDS.get(sport);
        if (ids == null) throw new IllegalArgumentException("Unknown sport: " + sport);
        return ids;
    }
}
