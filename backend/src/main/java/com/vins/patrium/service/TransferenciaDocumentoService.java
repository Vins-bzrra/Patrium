package com.vins.patrium.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.vins.patrium.dto.resposta.DocumentoTransferenciaRespostaDTO;
import com.vins.patrium.entity.AcaoAuditoria;
import com.vins.patrium.entity.DocumentoTransferencia;
import com.vins.patrium.entity.ItemTransferencia;
import com.vins.patrium.entity.OrigemDocumento;
import com.vins.patrium.entity.PapelItemTransferencia;
import com.vins.patrium.entity.ParteTermo;
import com.vins.patrium.entity.StatusTransferencia;
import com.vins.patrium.entity.StatusUsuario;
import com.vins.patrium.entity.TipoTransferencia;
import com.vins.patrium.entity.Transferencia;
import com.vins.patrium.entity.UnidadeOrganizacional;
import com.vins.patrium.entity.UserRole;
import com.vins.patrium.entity.Users;
import com.vins.patrium.infraestrutura.pdf.GeradorPdf;
import com.vins.patrium.repository.DocumentoTransferenciaRepository;
import com.vins.patrium.repository.TransferenciaRepository;
import com.vins.patrium.repository.UsersRepository;

import jakarta.transaction.Transactional;

/**
 * Termo de transferência: geração digital (assinada pela empresa e depois por quem recebe),
 * upload de termo físico já assinado (PDF ou imagens) e emissão do PDF armazenado.
 */
@Service
public class TransferenciaDocumentoService {

	private static final List<StatusTransferencia> STATUS_QUE_ACEITAM_DOCUMENTO = List.of(StatusTransferencia.APROVADA,
			StatusTransferencia.EM_TRANSITO);
	private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	private final TransferenciaRepository transferenciaRepository;
	private final DocumentoTransferenciaRepository repository;
	private final AuditoriaService auditoriaService;
	private final TemplateEngine templateEngine;
	private final GeradorPdf geradorPdf;
	private final ParametroService parametroService;
	private final UsersRepository usersRepository;
	private final PasswordEncoder passwordEncoder;
	private final ChamadoService chamadoService;

	public TransferenciaDocumentoService(TransferenciaRepository transferenciaRepository,
			DocumentoTransferenciaRepository repository, AuditoriaService auditoriaService,
			TemplateEngine templateEngine, GeradorPdf geradorPdf, ParametroService parametroService,
			UsersRepository usersRepository, PasswordEncoder passwordEncoder, ChamadoService chamadoService) {
		this.transferenciaRepository = transferenciaRepository;
		this.repository = repository;
		this.auditoriaService = auditoriaService;
		this.templateEngine = templateEngine;
		this.geradorPdf = geradorPdf;
		this.parametroService = parametroService;
		this.usersRepository = usersRepository;
		this.passwordEncoder = passwordEncoder;
		this.chamadoService = chamadoService;
	}

	@Transactional
	public void gerar(Long transferenciaId, Users ator) {
		Transferencia transferencia = buscarAceitandoDocumento(transferenciaId);
		for (ParteTermo parte : partesExigidas(transferencia)) {
			DocumentoTransferencia documento = repository.findByTransferenciaIdAndParte(transferenciaId, parte)
					.orElseGet(DocumentoTransferencia::new);

			documento.setTransferencia(transferencia);
			documento.setParte(parte);
			documento.setUnidadeSignataria(unidadeSignataria(transferencia, parte));
			documento.setOrigem(OrigemDocumento.GERADO);
			documento.setNomeArquivo(numeroDoDocumento(transferencia) + nomeSufixo(parte) + ".pdf");
			documento.setAssinadoPor(null);
			documento.setDataAssinatura(null);
			documento.setHashSha256(null);
			documento.setEnviadoPor(ator);
			documento.setCriadoEm(LocalDateTime.now());
			documento.setConteudo(renderizar(documento));
			repository.save(documento);
		}

		registrar(transferencia, ator, "Termo(s) de transferência gerado(s) digitalmente (aguardando assinatura de quem recebe).");
	}

	/** Gera o termo ao enviar os itens, se ainda não houver documento. */
	@Transactional
	public void gerarSeAusente(Long transferenciaId, Users ator) {
		Transferencia transferencia = buscarOuFalhar(transferenciaId);
		boolean completo = partesExigidas(transferencia).stream()
				.allMatch(parte -> repository.findByTransferenciaIdAndParte(transferenciaId, parte).isPresent());
		if (!completo) {
			gerar(transferenciaId, ator);
		}
	}

	@Transactional
	public void enviarArquivos(Long transferenciaId, ParteTermo parte, List<MultipartFile> arquivos, Users ator) {
		Transferencia transferencia = buscarAceitandoDocumento(transferenciaId);
		byte[] pdf = montarPdf(arquivos);

		DocumentoTransferencia documento = repository.findByTransferenciaIdAndParte(transferenciaId, parte)
				.orElseGet(DocumentoTransferencia::new);
		documento.setTransferencia(transferencia);
		documento.setParte(parte);
		documento.setUnidadeSignataria(unidadeSignataria(transferencia, parte));
		documento.setOrigem(OrigemDocumento.UPLOAD);
		documento.setNomeArquivo(numeroDoDocumento(transferencia) + nomeSufixo(parte) + "-digitalizado.pdf");
		documento.setConteudo(pdf);
		documento.setAssinadoPor(null);
		documento.setDataAssinatura(null);
		documento.setHashSha256(null);
		documento.setEnviadoPor(ator);
		documento.setCriadoEm(LocalDateTime.now());
		repository.save(documento);

		registrar(transferencia, ator, "Termo de " + descricaoParte(parte) + " assinado enviado como arquivo (" + arquivos.size() + " arquivo(s)).");
	}

	/**
	 * Assina o termo em nome de quem efetivamente recebeu os itens.
	 *
	 * <p>Cliente externo (USER) logado no próprio chamado: assina em nome dele mesmo, sem
	 * reautenticação (é a própria sessão dele). Equipe interna (ADMIN/OPERATOR): a matrícula e a
	 * senha informadas são de quem está fisicamente recebendo — reautenticadas aqui mesmo que
	 * sejam diferentes de quem está logado operando a tela, para a assinatura não poder ser
	 * aplicada em nome de outra pessoa.
	 */
	@Transactional
	public void assinar(Long transferenciaId, ParteTermo parte, String matricula, String senha, Users operador) {
		Transferencia transferencia = buscarOuFalhar(transferenciaId);
		if (transferencia.getStatus() != StatusTransferencia.EM_TRANSITO) {
			throw new RuntimeException("O termo só pode ser assinado com a transferência em trânsito.");
		}

		DocumentoTransferencia documento = repository.findByTransferenciaIdAndParte(transferenciaId, parte)
				.orElseThrow(() -> new RuntimeException("Esta transferência não possui o termo de " + descricaoParte(parte) + "."));
		if (documento.getOrigem() != OrigemDocumento.GERADO) {
			throw new RuntimeException("Documentos enviados como arquivo já vêm assinados e não recebem assinatura digital.");
		}
		if (documento.getDataAssinatura() != null) {
			throw new RuntimeException("O termo já foi assinado.");
		}

		Users assinante = resolverAssinante(transferencia, documento, matricula, senha, operador);
		if (transferencia.getTipo() == TipoTransferencia.ENTRE_UNIDADES
				&& parametroService.flag(ParametroService.TRANSFERENCIA_SEGREGA_SOLICITANTE, true)
				&& assinante.getId().equals(transferencia.getSolicitante().getId())) {
			throw new RuntimeException("Quem solicitou a transferência entre unidades não pode assinar o recebimento dela.");
		}
		exigirAssinanteDaUnidade(documento, assinante);

		documento.setAssinadoPor(assinante);
		documento.setDataAssinatura(LocalDateTime.now());

		byte[] pdf = renderizar(documento);
		documento.setConteudo(pdf);
		documento.setHashSha256(sha256Hex(pdf));
		repository.save(documento);

		registrar(transferencia, assinante, "Termo de " + descricaoParte(parte) + " assinado por " + nomeCompleto(assinante)
				+ " (selo de integridade: hash SHA-256 " + documento.getHashSha256() + ").");

		if (transferencia.getChamado() != null) {
			chamadoService.anotar(transferencia.getChamado(), nomeCompleto(assinante) + " assinou o termo de " + descricaoParte(parte) + ".", assinante);
		}
	}

	/**
	 * Cliente externo assina em nome dele mesmo (sem reautenticação — é a própria sessão), desde
	 * que a transferência tenha nascido de um chamado dele. Equipe interna precisa reautenticar
	 * quem está fisicamente recebendo via matrícula/senha.
	 */
	private Users resolverAssinante(Transferencia transferencia, DocumentoTransferencia documento, String matricula, String senha,
			Users operador) {
		if (operador.getUserRole() == UserRole.USER) {
			// Cliente externo assina só o termo de recebimento dos itens entregues à unidade dele.
			boolean daSuaUnidade = operador.getUnidade() != null && documento.getUnidadeSignataria() != null
					&& operador.getUnidade().getId().equals(documento.getUnidadeSignataria().getId());
			if (transferencia.getChamado() == null || !ChamadoService.podeVer(transferencia.getChamado(), operador)
					|| documento.getParte() != ParteTermo.RECEBEDOR_ENTREGA || !daSuaUnidade) {
				throw new RuntimeException("Você não pode assinar esta transferência.");
			}
			return operador;
		}
		return autenticarAssinante(matricula, senha);
	}

	/** Quem assina responde pela unidade do termo; ADMIN pode assinar quando a unidade não tem ninguém ativo. */
	private static void exigirAssinanteDaUnidade(DocumentoTransferencia documento, Users assinante) {
		UnidadeOrganizacional unidade = documento.getUnidadeSignataria();
		if (unidade == null || assinante.getUserRole() == UserRole.ADMIN) {
			return;
		}
		if (assinante.getUnidade() == null || !unidade.getId().equals(assinante.getUnidade().getId())) {
			throw new RuntimeException("Quem assina precisa pertencer à unidade " + unidade.getNome() + ".");
		}
	}

	/**
	 * Confere matrícula e senha de quem está assinando. Mesma mensagem de erro para matrícula
	 * inexistente, usuário inativo ou senha incorreta, para não revelar qual delas falhou.
	 */
	private Users autenticarAssinante(String matricula, String senha) {
		if (matricula == null || matricula.isBlank() || senha == null || senha.isBlank()) {
			throw new RuntimeException("Informe a matrícula e a senha de quem está recebendo para assinar.");
		}
		Users assinante = usersRepository.findByRegistrationNumber(matricula.trim())
				.orElseThrow(() -> new RuntimeException("Matrícula ou senha inválidas."));
		if (assinante.getStatus() == StatusUsuario.INATIVO || !passwordEncoder.matches(senha, assinante.getPassword())) {
			throw new RuntimeException("Matrícula ou senha inválidas.");
		}
		return assinante;
	}

	/**
	 * Código impresso no selo. Não é o hash do PDF (o PDF não pode conter o próprio hash): é o
	 * SHA-256 de termo + assinante + instante da assinatura, recalculável a partir do banco.
	 */
	private String codigoVerificacao(Transferencia transferencia, Users assinante, LocalDateTime dataAssinatura) {
		String base = numeroDoDocumento(transferencia) + "|" + assinante.getId() + "|" + dataAssinatura;
		String hex = sha256Hex(base.getBytes(java.nio.charset.StandardCharsets.UTF_8)).substring(0, 16).toUpperCase();
		return hex.replaceAll("(.{4})(?!$)", "$1 ");
	}

	/**
	 * Termos que a transferência precisa ter. Transferência interna só exige termo se o parâmetro
	 * TRANSFERENCIA_EXIGE_TERMO_INTERNA estiver ligado (padrão: não exige).
	 */
	public List<ParteTermo> partesExigidas(Transferencia transferencia) {
		if (transferencia.getTipo() == TipoTransferencia.INTERNA
				&& !parametroService.flag(ParametroService.TRANSFERENCIA_EXIGE_TERMO_INTERNA, false)) {
			return List.of();
		}
		return ParteTermo.exigidasPara(transferencia.getTipo());
	}

	/** Itens que compõem o termo de cada parte: o setor recebe os entregues; o depósito/manutenção, os recolhidos. */
	private static List<ItemTransferencia> itensDaParte(Transferencia transferencia, ParteTermo parte) {
		boolean recolhimento = parte == ParteTermo.RECEBEDOR_RECOLHIMENTO;
		return transferencia.getItens().stream()
				.filter(it -> (it.getPapel() == PapelItemTransferencia.RECOLHIDO) == recolhimento)
				.toList();
	}

	private static UnidadeOrganizacional unidadeSignataria(Transferencia transferencia, ParteTermo parte) {
		return itensDaParte(transferencia, parte).stream().map(ItemTransferencia::getUnidadeDestino)
				.filter(Objects::nonNull).findFirst().orElse(transferencia.getUnidadeDestino());
	}

	private static String descricaoParte(ParteTermo parte) {
		return parte == ParteTermo.RECEBEDOR_ENTREGA ? "recebimento" : "recolhimento";
	}

	private static String nomeSufixo(ParteTermo parte) {
		return parte == ParteTermo.RECEBEDOR_ENTREGA ? "" : "-recolhimento";
	}

	private static String sha256Hex(byte[] dados) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	public DocumentoTransferencia buscarDocumento(Long transferenciaId, ParteTermo parte) {
		return repository.findByTransferenciaIdAndParte(transferenciaId, parte)
				.orElseThrow(() -> new RuntimeException("Esta transferência não possui o termo de " + descricaoParte(parte) + "."));
	}

	/** Termos de cada transferência, sem o conteúdo binário; uma transferência pode ter um por parte. */
	public Map<Long, List<DocumentoTransferenciaRespostaDTO>> metadados(Collection<Long> transferenciaIds) {
		if (transferenciaIds.isEmpty()) {
			return Map.of();
		}
		return repository.buscarMetadados(transferenciaIds).stream()
				.collect(Collectors.groupingBy(DocumentoTransferenciaRespostaDTO::getTransferenciaId));
	}

	private byte[] renderizar(DocumentoTransferencia documento) {
		Transferencia transferencia = documento.getTransferencia();

		List<ItemTransferencia> itens = itensDaParte(transferencia, documento.getParte());
		Context contexto = new Context();
		contexto.setVariable("titulo", documento.getParte() == ParteTermo.RECEBEDOR_ENTREGA ? "Termo de Recebimento" : "Termo de Recolhimento");
		contexto.setVariable("numero", numeroDoDocumento(transferencia));
		contexto.setVariable("transferencia", transferencia);
		contexto.setVariable("itens", itens);
		contexto.setVariable("substituicoes", itens.stream().filter(it -> it.getSubstitui() != null).toList());
		contexto.setVariable("empresa", parametroService.empresaNome());
		contexto.setVariable("dataGeracao", documento.getCriadoEm().format(FORMATO_DATA));
		contexto.setVariable("dataSolicitacao", transferencia.getDataSolicitacao().format(FORMATO_DATA));
		if (documento.getDataAssinatura() != null) {
			Users assinante = documento.getAssinadoPor();
			contexto.setVariable("assinadoPor", nomeCompleto(assinante));
			contexto.setVariable("dataAssinatura", documento.getDataAssinatura().format(FORMATO_DATA));
			contexto.setVariable("assinadoPorInterno", assinante.getUserRole() != UserRole.USER);
			contexto.setVariable("codigoVerificacao", codigoVerificacao(transferencia, assinante, documento.getDataAssinatura()));
		}

		String html = templateEngine.process("documento-transferencia", contexto);
		return geradorPdf.gerarPdfAPartirDeHtml(html);
	}

	/** Um único PDF é aceito como está; uma ou mais imagens JPEG viram um PDF de uma página por imagem. */
	private byte[] montarPdf(List<MultipartFile> arquivos) {
		if (arquivos == null || arquivos.isEmpty()) {
			throw new RuntimeException("Envie um PDF ou imagens JPG/JPEG do termo assinado.");
		}

		int tamanhoMaxMb = parametroService.uploadTamanhoMaxMb();
		int maxImagens = parametroService.uploadMaxImagens();
		for (MultipartFile arquivo : arquivos) {
			if (arquivo.getSize() > tamanhoMaxMb * 1024L * 1024L) {
				throw new RuntimeException("O arquivo " + arquivo.getOriginalFilename() + " passa do limite de "
						+ tamanhoMaxMb + " MB.");
			}
		}

		try {
			if (arquivos.size() == 1 && ehPdf(arquivos.get(0).getBytes())) {
				return arquivos.get(0).getBytes();
			}
			if (arquivos.size() > maxImagens) {
				throw new RuntimeException("Envie no máximo " + maxImagens + " imagens.");
			}

			try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
				for (MultipartFile arquivo : arquivos) {
					byte[] bytes = arquivo.getBytes();
					if (!ehJpeg(bytes)) {
						throw new RuntimeException("Arquivo inválido: " + arquivo.getOriginalFilename()
								+ ". Envie um único PDF ou apenas imagens JPG/JPEG.");
					}
					adicionarPaginaComImagem(pdf, bytes, arquivo.getOriginalFilename());
				}
				pdf.save(saida);
				return saida.toByteArray();
			}
		} catch (IOException e) {
			throw new RuntimeException("Falha ao processar os arquivos enviados.", e);
		}
	}

	private void adicionarPaginaComImagem(PDDocument pdf, byte[] bytes, String nome) throws IOException {
		PDImageXObject imagem = PDImageXObject.createFromByteArray(pdf, bytes, nome);
		PDRectangle a4 = PDRectangle.A4;
		float margem = 20;
		float escala = Math.min(1f, Math.min((a4.getWidth() - 2 * margem) / imagem.getWidth(),
				(a4.getHeight() - 2 * margem) / imagem.getHeight()));
		float largura = imagem.getWidth() * escala;
		float altura = imagem.getHeight() * escala;

		PDPage pagina = new PDPage(a4);
		pdf.addPage(pagina);
		try (PDPageContentStream conteudo = new PDPageContentStream(pdf, pagina)) {
			conteudo.drawImage(imagem, (a4.getWidth() - largura) / 2, (a4.getHeight() - altura) / 2, largura, altura);
		}
	}

	private static boolean ehPdf(byte[] b) {
		return b.length > 4 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F';
	}

	private static boolean ehJpeg(byte[] b) {
		return b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
	}

	private Transferencia buscarAceitandoDocumento(Long transferenciaId) {
		Transferencia transferencia = buscarOuFalhar(transferenciaId);
		if (!STATUS_QUE_ACEITAM_DOCUMENTO.contains(transferencia.getStatus())) {
			throw new RuntimeException("O documento só pode ser gerado ou enviado com a transferência aprovada ou em trânsito.");
		}
		return transferencia;
	}

	private Transferencia buscarOuFalhar(Long transferenciaId) {
		return transferenciaRepository.findById(transferenciaId)
				.orElseThrow(() -> new RuntimeException("Transferência não encontrada"));
	}

	private void registrar(Transferencia transferencia, Users ator, String texto) {
		auditoriaService.registrar("Transferencia", transferencia.getId(), AcaoAuditoria.ATUALIZACAO, ator, null, null, texto);
	}

	private static String nomeCompleto(Users user) {
		return user.getName() + " " + user.getLastName();
	}

	private String numeroDoDocumento(Transferencia transferencia) {
		return "TR-" + transferencia.getDataSolicitacao().getYear() + "-" + String.format("%06d", transferencia.getId());
	}
}
