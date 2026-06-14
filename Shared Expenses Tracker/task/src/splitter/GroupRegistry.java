package splitter;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class GroupRegistry {

    private final Map<String, Set<String>> groups = new HashMap<>();

    public void create(String name, Collection<String> members) {
        groups.put(name, new TreeSet<>(members));
    }

    public void add(String name, Collection<String> members) {
        groups.get(name).addAll(members);
    }

    public void remove(String name, Collection<String> members) {
        groups.get(name).removeAll(members);
    }

    public boolean exists(String name) {
        return groups.containsKey(name);
    }

    public Set<String> get(String name) {
        return groups.get(name);
    }
}
