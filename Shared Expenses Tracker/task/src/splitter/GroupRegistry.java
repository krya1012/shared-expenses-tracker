package splitter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

@Service
@Transactional
public class GroupRegistry {

    private final GroupRepository repository;

    public GroupRegistry(GroupRepository repository) {
        this.repository = repository;
    }

    public void create(String name, Collection<String> members) {
        GroupEntity entity = repository.findById(name).orElseGet(() -> new GroupEntity(name));
        entity.getMembers().clear();
        entity.getMembers().addAll(members);
        repository.save(entity);
    }

    public void add(String name, Collection<String> members) {
        GroupEntity entity = repository.findById(name).orElseThrow();
        entity.getMembers().addAll(members);
        repository.save(entity);
    }

    public void remove(String name, Collection<String> members) {
        GroupEntity entity = repository.findById(name).orElseThrow();
        entity.getMembers().removeAll(members);
        repository.save(entity);
    }

    public boolean exists(String name) {
        return repository.existsById(name);
    }

    public Set<String> get(String name) {
        return repository.findById(name)
                .map(entity -> (Set<String>) new TreeSet<>(entity.getMembers()))
                .orElse(Set.of());
    }
}
