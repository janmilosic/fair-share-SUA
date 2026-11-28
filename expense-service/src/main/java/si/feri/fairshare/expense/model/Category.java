package si.feri.fairshare.expense.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Kategorija stroškov znotraj skupine (npr. Hrana, Najemnina, Elektrika). */
@Entity
@Table(name = "categories", indexes = @Index(name = "idx_categories_group", columnList = "group_id"))
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_id", nullable = false)
    private String groupId;

    @Column(nullable = false)
    private String name;

    protected Category() {
        // potrebuje JPA
    }

    public Category(String groupId, String name) {
        this.groupId = groupId;
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getGroupId() {
        return groupId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
