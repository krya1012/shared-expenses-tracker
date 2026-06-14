package splitter;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.Set;
import java.util.TreeSet;

@Entity
@Table(name = "groups")
public class GroupEntity {

    @Id
    private String name;

    @ElementCollection
    @CollectionTable(name = "group_members", joinColumns = @JoinColumn(name = "group_name"))
    @Column(name = "member")
    private Set<String> members = new TreeSet<>();

    protected GroupEntity() {
    }

    public GroupEntity(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public Set<String> getMembers() {
        return members;
    }
}
