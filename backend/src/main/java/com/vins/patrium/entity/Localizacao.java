package com.vins.patrium.entity;

import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Localização física (sala, andar, depósito, prédio), independente da unidade organizacional
 * responsável pelo item. Um item pode estar oficialmente atribuído a uma UnidadeOrganizacional
 * e, ao mesmo tempo, fisicamente alocado em uma Localizacao diferente (ex.: em manutenção,
 * em trânsito, empréstimo temporário).
 */
@Entity
@Table(name = "localizacao")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Localizacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column
    private String descricao;

    @ManyToOne
    @JoinColumn(name = "unidade_organizacional_id", referencedColumnName = "id")
    @JsonIgnore
    private UnidadeOrganizacional unidadeOrganizacional;

    @Column(nullable = false)
    private Boolean ativa = true;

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
        Localizacao other = (Localizacao) obj;
        return Objects.equals(id, other.id);
    }
}
