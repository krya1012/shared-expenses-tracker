package splitter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GroupRegistry {

    private final Map<String, List<String>> groups = new HashMap<>();

    public void create(String name, List<String> members) {
        List<String> sorted = new ArrayList<>(members);
        sorted.sort(String::compareTo);
        groups.put(name, sorted);
    }

    public boolean exists(String name) {
        return groups.containsKey(name);
    }

    public List<String> get(String name) {
        return groups.get(name);
    }
}
