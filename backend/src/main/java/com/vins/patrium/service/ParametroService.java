package com.vins.patrium.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vins.patrium.dto.ParametrosDTO;
import com.vins.patrium.entity.AcaoAuditoria;
import com.vins.patrium.entity.Users;

/** Parâmetros operacionais editáveis em Administração → Parâmetros (tabela parametro). */
@Service
public class ParametroService {

	/** Teto técnico do upload: o limite do servidor (spring.servlet.multipart) é configurado acima disso. */
	public static final int UPLOAD_TAMANHO_MAX_MB_LIMITE = 50;

	private static final String EMPRESA_NOME = "EMPRESA_NOME";
	private static final String UPLOAD_TAMANHO_MAX_MB = "UPLOAD_TAMANHO_MAX_MB";
	private static final String UPLOAD_MAX_IMAGENS = "UPLOAD_MAX_IMAGENS";
	private static final String EMPRESTIMO_PRAZO_DIAS = "EMPRESTIMO_PRAZO_DIAS";
	/** Transferência interna (mesma unidade) exige termo de recebimento. Padrão: não exige. */
	public static final String TRANSFERENCIA_EXIGE_TERMO_INTERNA = "TRANSFERENCIA_EXIGE_TERMO_INTERNA";
	/** Aprovação para transferências internas e de manutenção. Padrão: exige. */
	public static final String TRANSFERENCIA_EXIGE_APROVACAO_SIMPLES = "TRANSFERENCIA_EXIGE_APROVACAO_SIMPLES";
	/** Quem solicitou uma transferência entre unidades não pode assinar o recebimento dela. Padrão: sim. */
	public static final String TRANSFERENCIA_SEGREGA_SOLICITANTE = "TRANSFERENCIA_SEGREGA_SOLICITANTE";

	private final JdbcTemplate jdbc;
	private final AuditoriaService auditoriaService;

	public ParametroService(JdbcTemplate jdbc, AuditoriaService auditoriaService) {
		this.jdbc = jdbc;
		this.auditoriaService = auditoriaService;
	}

	public ParametrosDTO obter() {
		Map<String, String> valores = new HashMap<>();
		jdbc.query("SELECT chave, valor FROM parametro", rs -> {
			valores.put(rs.getString("chave"), rs.getString("valor"));
		});
		return new ParametrosDTO(
				valores.getOrDefault(EMPRESA_NOME, "Patrium"),
				inteiro(valores.get(UPLOAD_TAMANHO_MAX_MB), 10),
				inteiro(valores.get(UPLOAD_MAX_IMAGENS), 20),
				inteiro(valores.get(EMPRESTIMO_PRAZO_DIAS), 15));
	}

	public String empresaNome() {
		return obter().getEmpresaNome();
	}

	public int uploadTamanhoMaxMb() {
		return obter().getUploadTamanhoMaxMb();
	}

	public int uploadMaxImagens() {
		return obter().getUploadMaxImagens();
	}

	/** Lê um parâmetro booleano (true/false) da tabela parametro, ou o padrão se não estiver cadastrado. */
	public boolean flag(String chave, boolean padrao) {
		List<String> valores = jdbc.queryForList("SELECT valor FROM parametro WHERE chave = ?", String.class, chave);
		return valores.isEmpty() ? padrao : Boolean.parseBoolean(valores.get(0).trim());
	}

	public int emprestimoPrazoDias() {
		return obter().getEmprestimoPrazoDias();
	}

	@Transactional
	public ParametrosDTO atualizar(ParametrosDTO dto, Users ator) {
		ParametrosDTO atual = obter();

		String empresa = dto.getEmpresaNome() != null ? dto.getEmpresaNome().trim() : atual.getEmpresaNome();
		if (empresa.isEmpty() || empresa.length() > 120) {
			throw new IllegalArgumentException("O nome da empresa deve ter entre 1 e 120 caracteres.");
		}
		int tamanho = validar(dto.getUploadTamanhoMaxMb(), atual.getUploadTamanhoMaxMb(), 1, UPLOAD_TAMANHO_MAX_MB_LIMITE,
				"O tamanho máximo de arquivo");
		int imagens = validar(dto.getUploadMaxImagens(), atual.getUploadMaxImagens(), 1, 50, "A quantidade máxima de imagens");
		int prazo = validar(dto.getEmprestimoPrazoDias(), atual.getEmprestimoPrazoDias(), 1, 365, "O prazo de empréstimo");

		salvar(EMPRESA_NOME, empresa);
		salvar(UPLOAD_TAMANHO_MAX_MB, String.valueOf(tamanho));
		salvar(UPLOAD_MAX_IMAGENS, String.valueOf(imagens));
		salvar(EMPRESTIMO_PRAZO_DIAS, String.valueOf(prazo));

		ParametrosDTO novo = obter();
		auditoriaService.registrar("Parametro", 0L, AcaoAuditoria.ATUALIZACAO, ator, resumo(atual), resumo(novo),
				"Parâmetros operacionais alterados");
		return novo;
	}

	private void salvar(String chave, String valor) {
		if (jdbc.update("UPDATE parametro SET valor = ? WHERE chave = ?", valor, chave) == 0) {
			jdbc.update("INSERT INTO parametro (chave, valor) VALUES (?, ?)", chave, valor);
		}
	}

	private static int validar(Integer valor, int atual, int min, int max, String nome) {
		int v = valor != null ? valor : atual;
		if (v < min || v > max) {
			throw new IllegalArgumentException(nome + " deve estar entre " + min + " e " + max + ".");
		}
		return v;
	}

	private static int inteiro(String valor, int padrao) {
		try {
			return valor != null ? Integer.parseInt(valor) : padrao;
		} catch (NumberFormatException e) {
			return padrao;
		}
	}

	private static String resumo(ParametrosDTO p) {
		String texto = p.getEmpresaNome() + "; " + p.getUploadTamanhoMaxMb() + " MB; " + p.getUploadMaxImagens()
				+ " imagens; " + p.getEmprestimoPrazoDias() + " dias";
		return texto.length() > 255 ? texto.substring(0, 255) : texto;
	}
}
