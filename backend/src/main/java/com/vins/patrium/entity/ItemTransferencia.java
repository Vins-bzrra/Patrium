package com.vins.patrium.entity;

import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Item participante de uma transferência, com a "fotografia" de sua unidade/localização
 * de origem no momento da solicitação (necessário pois itens de um mesmo lote podem vir
 * de lugares diferentes).
 */
@Entity
@Table(name = "item_transferencia")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ItemTransferencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "transferencia_id", referencedColumnName = "id", nullable = false)
    @JsonIgnore
    private Transferencia transferencia;

    @ManyToOne
    @JoinColumn(name = "item_id", referencedColumnName = "id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "unidade_origem_id", referencedColumnName = "id", nullable = false)
    private UnidadeOrganizacional unidadeOrigem;

    @ManyToOne
    @JoinColumn(name = "localizacao_origem_id", referencedColumnName = "id")
    private Localizacao localizacaoOrigem;

    /** Papel do item na transferência (movimentado, entregue ou recolhido). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PapelItemTransferencia papel = PapelItemTransferencia.MOVIMENTADO;

    /** Destino próprio do item. Em tipos simples é o destino da transferência. */
    @ManyToOne
    @JoinColumn(name = "unidade_destino_id", referencedColumnName = "id")
    private UnidadeOrganizacional unidadeDestino;

    @ManyToOne
    @JoinColumn(name = "localizacao_destino_id", referencedColumnName = "id")
    private Localizacao localizacaoDestino;

    /** Em uma substituição, o item entregue aponta para o recolhido que ele substitui. */
    @ManyToOne
    @JoinColumn(name = "substitui_id", referencedColumnName = "id")
    @JsonIgnore
    private ItemTransferencia substitui;

    /** Status que o item recolhido recebe ao chegar ao destino (ex.: MANUTENCAO). */
    @Enumerated(EnumType.STRING)
    @Column(name = "status_final_item")
    private StatusItem statusFinalItem;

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
        ItemTransferencia other = (ItemTransferencia) obj;
        return Objects.equals(id, other.id);
    }
}
