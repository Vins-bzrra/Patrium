package com.vins.patrium.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Representa qualquer agrupamento organizacional responsável por itens: setor, departamento,
 * filial, depósito ou o locatário de equipamentos (ex.: uma Prefeitura). Autor-referenciada para
 * suportar hierarquia (ex.: Prefeitura -> Secretaria -> Subsecretaria) tanto para uso interno
 * quanto para locação.
 */
@Entity
@Table(name = "unidade_organizacional")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UnidadeOrganizacional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(unique = true)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoUnidadeOrganizacional tipo;

    @Column
    private String descricao;

    @ManyToOne
    @JoinColumn(name = "unidade_pai_id", referencedColumnName = "id")
    @JsonIgnore
    private UnidadeOrganizacional unidadePai;

    @OneToMany(mappedBy = "unidadePai")
    @JsonIgnore
    private List<UnidadeOrganizacional> subunidades = new ArrayList<>();

    @Column(nullable = false)
    private Boolean ativa = true;

    @Column
    private LocalDateTime dataInativacao;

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
        UnidadeOrganizacional other = (UnidadeOrganizacional) obj;
        return Objects.equals(id, other.id);
    }
}
