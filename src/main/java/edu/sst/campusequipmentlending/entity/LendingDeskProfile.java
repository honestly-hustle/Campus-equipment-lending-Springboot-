package edu.sst.campusequipmentlending.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "lending_desk_profiles",
        uniqueConstraints = @UniqueConstraint(name = "uk_lending_desk_email", columnNames = "email")
)
public class LendingDeskProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "desk_name", nullable = false, length = 120)
    private String deskName;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "equipment_summary", nullable = false, length = 1000)
    private String equipmentSummary;

    @ElementCollection
    @CollectionTable(
            name = "lending_desk_categories",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @Column(name = "category", nullable = false, length = 60)
    private Set<String> categories = new HashSet<>();

    public LendingDeskProfile() {
    }

    public Long getId() {
        return id;
    }

    public String getDeskName() {
        return deskName;
    }

    public void setDeskName(String deskName) {
        this.deskName = deskName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getEquipmentSummary() {
        return equipmentSummary;
    }

    public void setEquipmentSummary(String equipmentSummary) {
        this.equipmentSummary = equipmentSummary;
    }

    public Set<String> getCategories() {
        return categories;
    }

    public void setCategories(Set<String> categories) {
        this.categories.clear();
        if (categories != null) {
            this.categories.addAll(categories);
        }
    }
}
