package com.vins.patrium.dto.resposta;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.vins.patrium.entity.OrigemDocumento;
import com.vins.patrium.entity.ParteTermo;

import lombok.Getter;

@Getter
public class DocumentoTransferenciaRespostaDTO {

	@JsonIgnore
	private final Long transferenciaId;
	private final String origem;
	private final String nomeArquivo;
	private final String criadoEm;
	private final String enviadoPorNome;
	private final boolean assinado;
	private final String assinadoPorNome;
	private final String dataAssinatura;
	private final boolean aptoParaRecebimento;
	/** Hash SHA-256 (hex) do PDF no momento da assinatura (selo de integridade); null se ainda não assinado. */
	private final String hashSha256;
	/** true quando quem assinou é ADMIN/OPERATOR (equipe interna); false para cliente externo (USER). */
	private final boolean assinadoPorInterno;
	/** Parte que recebe e assina este termo (recebimento dos itens ou recolhimento). */
	private final String parte;

	public DocumentoTransferenciaRespostaDTO(Long transferenciaId, OrigemDocumento origem, String nomeArquivo,
			LocalDateTime criadoEm, String enviadoPorNome, String assinadoPorNome, LocalDateTime dataAssinatura,
			String hashSha256, boolean assinadoPorInterno, ParteTermo parte) {
		this.transferenciaId = transferenciaId;
		this.origem = origem.name();
		this.nomeArquivo = nomeArquivo;
		this.criadoEm = criadoEm.toString();
		this.enviadoPorNome = enviadoPorNome;
		this.assinado = dataAssinatura != null;
		this.assinadoPorNome = dataAssinatura != null ? assinadoPorNome : null;
		this.dataAssinatura = dataAssinatura != null ? dataAssinatura.toString() : null;
		this.aptoParaRecebimento = origem == OrigemDocumento.UPLOAD || dataAssinatura != null;
		this.hashSha256 = dataAssinatura != null ? hashSha256 : null;
		this.assinadoPorInterno = dataAssinatura != null && assinadoPorInterno;
		this.parte = parte.name();
	}
}
