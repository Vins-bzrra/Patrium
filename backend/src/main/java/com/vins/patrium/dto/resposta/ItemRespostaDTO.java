package com.vins.patrium.dto.resposta;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.vins.patrium.entity.Item;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ItemRespostaDTO {

	private Long id;
	private String marca;
	private String modelo;
	private String patrimonio;
	private String dataAquisicao;
	private String fornecedor;
	private BigDecimal valorAquisicao;
	private Long unidadeResponsavelId;
	private String unidadeResponsavelNome;
	private Long localizacaoId;
	private String localizacaoNome;
	private Long categoriaId;
	private String categoriaNome;
	private String status;
	private String condicao;
	private String numeroSerie;
	private String descricao;
	private String responsavelAtual;
	private String dataBaixa;
	private String motivoBaixa;
	private String observacaoBaixa;
	private String emprestadoEm;
	private String devolucaoPrevista;
	private boolean emprestimoVencido;

	public static ItemRespostaDTO de(Item item) {
		boolean vencido = item.getResponsavelAtual() != null && item.getEmprestimoDevolucaoPrevista() != null
				&& item.getEmprestimoDevolucaoPrevista().isBefore(LocalDate.now());
		return new ItemRespostaDTO(
				item.getId(),
				item.getMarca(),
				item.getModelo(),
				item.getPatrimonio(),
				item.getDataAquisicao() != null ? item.getDataAquisicao().toString() : null,
				item.getFornecedor(),
				item.getValorAquisicao(),
				item.getUnidadeResponsavel() != null ? item.getUnidadeResponsavel().getId() : null,
				item.getUnidadeResponsavel() != null ? item.getUnidadeResponsavel().getNome() : null,
				item.getLocalizacao() != null ? item.getLocalizacao().getId() : null,
				item.getLocalizacao() != null ? item.getLocalizacao().getNome() : null,
				item.getCategoria() != null ? item.getCategoria().getId() : null,
				item.getCategoria() != null ? item.getCategoria().getNome() : null,
				item.getStatus() != null ? item.getStatus().name() : null,
				item.getCondicao() != null ? item.getCondicao().name() : null,
				item.getNumeroSerie(),
				item.getDescricao(),
				item.getResponsavelAtual(),
				item.getDataBaixa() != null ? item.getDataBaixa().toString() : null,
				item.getMotivoBaixa() != null ? item.getMotivoBaixa().name() : null,
				item.getObservacaoBaixa(),
				item.getEmprestimoData() != null ? item.getEmprestimoData().toString() : null,
				item.getEmprestimoDevolucaoPrevista() != null ? item.getEmprestimoDevolucaoPrevista().toString() : null,
				vencido);
	}
}
