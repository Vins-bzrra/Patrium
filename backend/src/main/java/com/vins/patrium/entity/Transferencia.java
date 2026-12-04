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
 * Agregado que representa a operação de negócio de mover um ou mais itens para uma nova
 * unidade responsável e/ou localização física. A origem de cada item é registrada
 * individualmente em ItemTransferencia, pois itens de um mesmo lote podem vir de lugares
 * diferentes; o destino é único para toda a transferência.
 */
@Entity
@Table(name = "transferencia")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Transferencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "unidade_destino_id", referencedColumnName = "id")
    private UnidadeOrganizacional unidadeDestino;

    @ManyToOne
    @JoinColumn(name = "localizacao_destino_id", referencedColumnName = "id")
    private Localizacao localizacaoDestino;

    /** Regras da transferência. Define aprovação, termos e destino dos itens. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoTransferencia tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusTransferencia status;

    @Column
    private String motivo;

    @Column
    private String observacao;

    @ManyToOne
    @JoinColumn(name = "solicitante_id", referencedColumnName = "id", nullable = false)
    private Users solicitante;

    @ManyToOne
    @JoinColumn(name = "responsavel_aprovacao_id", referencedColumnName = "id")
    private Users responsavelAprovacao;

    @ManyToOne
    @JoinColumn(name = "responsavel_recebimento_id", referencedColumnName = "id")
    private Users responsavelRecebimento;

    @Column(nullable = false)
    private LocalDateTime dataSolicitacao;

    @Column
    private LocalDateTime dataAprovacao;

    @Column
    private LocalDateTime dataEnvio;

    @Column
    private LocalDateTime dataRecebimento;

    @Column
    private LocalDateTime dataCancelamento;

    @Column
    private String motivoCancelamento;

    /** Chamado a partir do qual a transferência foi aberta (opcional). */
    @ManyToOne
    @JoinColumn(name = "chamado_id", referencedColumnName = "id")
    private Chamado chamado;

    @OneToMany(mappedBy = "transferencia", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<ItemTransferencia> itens = new ArrayList<>();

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
        Transferencia other = (Transferencia) obj;
        return Objects.equals(id, other.id);
    }
}
