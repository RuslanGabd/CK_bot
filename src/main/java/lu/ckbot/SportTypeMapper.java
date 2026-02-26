package lu.ckbot;

import java.util.Map;

public class SportTypeMapper {
    private static final Map<String, Integer> MAP = Map.of(
             "tennis", 1,
             "badminton", 2,
             "squash", 3,
             "padel", 4
    );

    public static int typeId(String sport) {
        var id = MAP.get(sport);
        if (id == null) throw new IllegalArgumentException("Unknown sport: " + sport);
        return id;
    }
}
