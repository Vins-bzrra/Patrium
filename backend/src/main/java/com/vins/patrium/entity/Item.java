package com.vins.patrium.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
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

@Entity
@Table(name = "item")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Item {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String marca;

	@Column(nullable = false)
	private String modelo;

	@Column(nullable = false, unique = true)
	private String patrimonio;

	@Column(nullable = false)
	private LocalDate dataAquisicao;

	@Column(nullable = false)
	private String fornecedor;

	/**
	 * Opcional: nem todo item precisa ter valor de aquisição registrado (ex.: itens muito
	 * antigos ou doados). Usado apenas para o relatório patrimonial.
	 */
	@Column(precision = 14, scale = 2)
	private BigDecimal valorAquisicao;

	/**
	 * Unidade oficialmente responsável pelo item (pode ser um setor interno ou o locatário).
	 */
	@ManyToOne
	@JoinColumn(name = "unidade_responsavel_id", referencedColumnName = "id", nullable = false)
	private UnidadeOrganizacional unidadeResponsavel;

	/**
	 * Localização física atual do item, que pode divergir da unidade responsável
	 * (ex.: item em manutenção, em trânsito, ou temporariamente alocado em outro lugar).
	 */
	@ManyToOne
	@JoinColumn(name = "localizacao_id", referencedColumnName = "id")
	private Localizacao localizacao;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private StatusItem status;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private CondicaoItem condicao;

	@ManyToOne
	@JoinColumn(name = "categoria_id", referencedColumnName = "id", nullable = false)
	private CategoriaItem categoria;

	@Column(unique = true)
	private String numeroSerie;

	@Column
	private String descricao;

	@Column
	private LocalDateTime dataBaixa;

	@Enumerated(EnumType.STRING)
	@Column
	private MotivoBaixa motivoBaixa;

	@Column
	private String observacaoBaixa;

	@Column
	private String usuarioBaixa;

	/**
	 * Quem está de posse do item no momento (atribuição/empréstimo), distinto da unidade
	 * oficialmente responsável. Null quando o item não está emprestado/atribuído a ninguém.
	 */
	@Column
	private String responsavelAtual;

	/** Preenchidos apenas enquanto o item está emprestado (responsável atual via empréstimo). */
	@Column
	private LocalDateTime emprestimoData;

	@Column
	private LocalDate emprestimoDevolucaoPrevista;

	@OneToMany(mappedBy = "item", cascade = { CascadeType.ALL, CascadeType.REMOVE })
	@OrderBy("movementDateTime DESC")
	@JsonIgnore
	private List<ItemMovementHistory> historicoMovimentacoes = new ArrayList<>();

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
		Item other = (Item) obj;
		return Objects.equals(id, other.id);
	}

}
