package com.vins.patrium.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "categoria_item")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CategoriaItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nome;

    @Column(nullable = false)
    private Boolean ativa = true;

    @ManyToOne
    @JoinColumn(name = "categoria_pai_id", referencedColumnName = "id")
    @JsonIgnore
    private CategoriaItem categoriaPai;

    @OneToMany(mappedBy = "categoriaPai")
    @JsonIgnore
    private List<CategoriaItem> subcategorias = new ArrayList<>();

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        CategoriaItem other = (CategoriaItem) obj;
        return Objects.equals(id, other.id);
    }
}
