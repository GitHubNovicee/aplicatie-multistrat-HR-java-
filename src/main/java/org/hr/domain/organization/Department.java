package org.hr.domain.organization;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hr.domain.common.BaseEntity;

/** RQ-02: ierarhie de departamente cu sef de departament. */
@Entity
@JsonRootName("department")
@Getter @Setter @NoArgsConstructor
public class Department extends BaseEntity {
    @NotBlank(message = "Department name is required!")
    @Size(max = 100, message = "Department name is too long!")
    @Column(nullable = false)
    @JsonProperty("name")
    private String name;
    @Size(max = 500)
    @Column(length = 500)
    private String description;
    @ManyToOne(optional = true)
    @JsonIgnoreProperties(value = {"head", "hibernateLazyInitializer", "handler"}, allowSetters = true)
    private Department parent;
    @ManyToOne(optional = true)
    @JsonIgnoreProperties(value = {"department", "manager", "hibernateLazyInitializer", "handler"}, allowSetters = true)
    private Employee head;
    private boolean active = true;

    public Department(String name, Department parent) {
        this.name = name;
        this.parent = parent;
    }
}
