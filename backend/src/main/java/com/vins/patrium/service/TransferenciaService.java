package com.vins.patrium.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.vins.patrium.dto.ParSubstituicaoDTO;
import com.vins.patrium.dto.TransferenciaCreateDTO;
import com.vins.patrium.entity.AcaoAuditoria;
import com.vins.patrium.entity.Item;
import com.vins.patrium.entity.ParteTermo;
import com.vins.patrium.entity.PapelItemTransferencia;
import com.vins.patrium.entity.TipoTransferencia;
import com.vins.patrium.entity.ItemMovementHistory;
import com.vins.patrium.entity.ItemTransferencia;
import com.vins.patrium.entity.Localizacao;
import com.vins.patrium.entity.DocumentoTransferencia;
import com.vins.patrium.entity.StatusItem;
import com.vins.patrium.entity.StatusTransferencia;
import com.vins.patrium.entity.Transferencia;
import com.vins.patrium.entity.UnidadeOrganizacional;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.DocumentoTransferenciaRepository;
import com.vins.patrium.repository.ItemMovementHistoryRepository;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.repository.ItemTransferenciaRepository;
import com.vins.patrium.repository.LocalizacaoRepository;
import com.vins.patrium.repository.TransferenciaRepository;
import com.vins.patrium.repository.UnidadeOrganizacionalRepository;

import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class TransferenciaService {

	private static final List<StatusTransferencia> STATUS_TRANSFERENCIA_ABERTA = List.of(StatusTransferencia.SOLICITADA,
			StatusTransferencia.APROVADA, StatusTransferencia.EM_TRANSITO);

	private TransferenciaRepository repository;
	private ItemTransferenciaRepository itemTransferenciaRepository;
	private ItemRepository itemRepository;
	private UnidadeOrganizacionalRepository unidadeRepository;
	private LocalizacaoRepository localizacaoRepository;
	private ItemMovementHistoryRepository historicoRepository;
	private AuditoriaService auditoriaService;
	private ChamadoService chamadoService;
	private TransferenciaDocumentoService documentoService;
	private ParametroService parametroService;
	private DocumentoTransferenciaRepository documentoRepository;

	@Transactional
	public Transferencia criar(TransferenciaCreateDTO dto, Users solicitante) {
		boolean temSubstituicao = dto.getSubstituicoes() != null && !dto.getSubstituicoes().isEmpty();
		boolean temItens = dto.getItemIds() != null && !dto.getItemIds().isEmpty();
		if (!temSubstituicao && !temItens) {
			throw new RuntimeException("Informe ao menos um item para a transferência.");
		}

		if (dto.getUnidadeDestinoId() == null && dto.getLocalizacaoDestinoId() == null && !temSubstituicao) {
			throw new RuntimeException("Informe a unidade de destino e/ou a localização de destino.");
		}

		TipoTransferencia tipo = dto.getTipo() != null ? dto.getTipo()
				: temSubstituicao ? TipoTransferencia.SUBSTITUICAO
				: dto.getUnidadeDestinoId() != null ? TipoTransferencia.ENTRE_UNIDADES : TipoTransferencia.INTERNA;
		if (tipo == TipoTransferencia.SUBSTITUICAO && !temSubstituicao) {
			throw new RuntimeException("Uma substituição precisa informar os pares de itens que entram e saem.");
		}
		if (tipo != TipoTransferencia.SUBSTITUICAO && temSubstituicao) {
			throw new RuntimeException("Pares de substituição só podem ser usados com o tipo SUBSTITUICAO.");
		}

		Transferencia transferencia = new Transferencia();
		transferencia.setTipo(tipo);
		transferencia.setSolicitante(solicitante);
		transferencia.setMotivo(dto.getMotivo());
		transferencia.setObservacao(dto.getObservacao());
		transferencia.setStatus(StatusTransferencia.SOLICITADA);
		// Aprovação é opcional para transferências internas e de manutenção, se o parâmetro permitir.
		boolean tipoSimples = tipo == TipoTransferencia.INTERNA || tipo == TipoTransferencia.MANUTENCAO_ENVIO
				|| tipo == TipoTransferencia.MANUTENCAO_RETORNO;
		if (tipoSimples && !parametroService.flag(ParametroService.TRANSFERENCIA_EXIGE_APROVACAO_SIMPLES, true)) {
			transferencia.setStatus(StatusTransferencia.APROVADA);
			transferencia.setDataAprovacao(LocalDateTime.now());
			transferencia.setResponsavelAprovacao(solicitante);
		}
		transferencia.setDataSolicitacao(LocalDateTime.now());

		if (dto.getChamadoId() != null) {
			transferencia.setChamado(chamadoService.buscarParaAbrirTransferencia(dto.getChamadoId()));
		}

		UnidadeOrganizacional unidadeDestino = null;
		if (dto.getUnidadeDestinoId() != null) {
			unidadeDestino = unidadeRepository.findById(dto.getUnidadeDestinoId())
					.orElseThrow(() -> new RuntimeException("Unidade de destino não encontrada"));
			transferencia.setUnidadeDestino(unidadeDestino);
		}

		Localizacao localizacaoDestino = null;
		if (dto.getLocalizacaoDestinoId() != null) {
			localizacaoDestino = localizacaoRepository.findById(dto.getLocalizacaoDestinoId())
					.orElseThrow(() -> new RuntimeException("Localização de destino não encontrada"));
			transferencia.setLocalizacaoDestino(localizacaoDestino);
		}

		if (temSubstituicao) {
			for (ParSubstituicaoDTO par : dto.getSubstituicoes()) {
				ItemTransferencia recolhido = novoItem(transferencia, par.getSaiItemId(), PapelItemTransferencia.RECOLHIDO,
						unidadeDoDestino(par.getSaiUnidadeDestinoId()), localizacaoDoDestino(par.getSaiLocalizacaoDestinoId()));
				recolhido.setStatusFinalItem(par.getSaiStatusFinal() != null ? par.getSaiStatusFinal() : StatusItem.REGISTRADO);
				transferencia.getItens().add(recolhido);

				ItemTransferencia entregue = novoItem(transferencia, par.getEntraItemId(), PapelItemTransferencia.ENTREGUE,
						unidadeDestino, localizacaoDestino);
				entregue.setSubstitui(recolhido);
				transferencia.getItens().add(entregue);
			}
		} else {
			for (Long itemId : dto.getItemIds()) {
				transferencia.getItens().add(novoItem(transferencia, itemId, PapelItemTransferencia.MOVIMENTADO,
						unidadeDestino, localizacaoDestino));
			}
		}

		Transferencia salva = repository.save(transferencia);

		auditoriaService.registrar("Transferencia", salva.getId(), AcaoAuditoria.CRIACAO, solicitante, null,
				StatusTransferencia.SOLICITADA.name(), "Transferência solicitada com " + salva.getItens().size() + " item(ns)");

		if (salva.getChamado() != null) {
			chamadoService.anotar(salva.getChamado(), "Transferência #" + salva.getId() + " aberta a partir deste chamado por "
					+ nome(solicitante) + ".", solicitante);
		}

		return salva;
	}

	@Transactional
	public Transferencia aprovar(Long id, Users responsavel) {
		Transferencia transferencia = buscarOuFalhar(id);
		exigirStatus(transferencia, StatusTransferencia.SOLICITADA);
		if (parametroService.flag(ParametroService.TRANSFERENCIA_SEGREGA_SOLICITANTE, true)
				&& transferencia.getSolicitante() != null && transferencia.getSolicitante().getId().equals(responsavel.getId())) {
			throw new RuntimeException("Quem solicitou a transferência não pode aprová-la. Peça a outro responsável.");
		}

		transferencia.setStatus(StatusTransferencia.APROVADA);
		transferencia.setResponsavelAprovacao(responsavel);
		transferencia.setDataAprovacao(LocalDateTime.now());

		Transferencia salva = repository.save(transferencia);

		auditoriaService.registrar("Transferencia", salva.getId(), AcaoAuditoria.MUDANCA_STATUS, responsavel,
				StatusTransferencia.SOLICITADA.name(), StatusTransferencia.APROVADA.name(), "Transferência aprovada");


		return salva;
	}

	@Transactional
	public Transferencia recusar(Long id, String motivo, Users responsavel) {
		Transferencia transferencia = buscarOuFalhar(id);
		exigirStatus(transferencia, StatusTransferencia.SOLICITADA);

		transferencia.setStatus(StatusTransferencia.RECUSADA);
		transferencia.setResponsavelAprovacao(responsavel);
		transferencia.setDataAprovacao(LocalDateTime.now());
		transferencia.setMotivoCancelamento(motivo);

		Transferencia salva = repository.save(transferencia);

		auditoriaService.registrar("Transferencia", salva.getId(), AcaoAuditoria.MUDANCA_STATUS, responsavel,
				StatusTransferencia.SOLICITADA.name(), StatusTransferencia.RECUSADA.name(),
				"Transferência recusada: " + motivo);


		return salva;
	}

	@Transactional
	public Transferencia enviar(Long id, Users responsavel) {
		Transferencia transferencia = buscarOuFalhar(id);
		exigirStatus(transferencia, StatusTransferencia.APROVADA);

		for (ItemTransferencia itemTransferencia : transferencia.getItens()) {
			Item item = itemTransferencia.getItem();
			item.setStatus(StatusItem.TRANSFERIDO);
			itemRepository.save(item);
		}

		transferencia.setStatus(StatusTransferencia.EM_TRANSITO);
		transferencia.setDataEnvio(LocalDateTime.now());

		Transferencia salva = repository.save(transferencia);

		auditoriaService.registrar("Transferencia", salva.getId(), AcaoAuditoria.MUDANCA_STATUS, responsavel,
				StatusTransferencia.APROVADA.name(), StatusTransferencia.EM_TRANSITO.name(), "Transferência enviada");

		documentoService.gerarSeAusente(salva.getId(), responsavel);

		return salva;
	}

	@Transactional
	public Transferencia receber(Long id, Users responsavel) {
		Transferencia transferencia = buscarOuFalhar(id);
		exigirStatus(transferencia, StatusTransferencia.EM_TRANSITO);

		List<DocumentoTransferencia> documentos = documentoRepository.findByTransferenciaId(id);
		for (ParteTermo parte : documentoService.partesExigidas(transferencia)) {
			DocumentoTransferencia documento = documentos.stream().filter(d -> d.getParte() == parte).findFirst()
					.orElseThrow(() -> new RuntimeException("Falta o termo de " + descricaoParte(parte)
							+ " anexado (gerado ou enviado como arquivo)."));
			if (!documento.isAptoParaRecebimento()) {
				throw new RuntimeException("O termo de " + descricaoParte(parte)
						+ " precisa ser assinado por quem recebe antes de confirmar o recebimento.");
			}
		}

		boolean substituicao = transferencia.getTipo() == TipoTransferencia.SUBSTITUICAO;
		for (ItemTransferencia itemTransferencia : transferencia.getItens()) {
			Item item = itemTransferencia.getItem();

			String responsavelAnterior = item.getUnidadeResponsavel().getNome();
			String localizacaoAnterior = item.getLocalizacao() != null ? item.getLocalizacao().getNome() : null;

			// Cada item vai para o próprio destino; sem destino próprio, vale o da transferência.
			UnidadeOrganizacional unidadeDestino = itemTransferencia.getUnidadeDestino() != null
					? itemTransferencia.getUnidadeDestino() : transferencia.getUnidadeDestino();
			Localizacao localizacaoDestino = itemTransferencia.getLocalizacaoDestino() != null
					? itemTransferencia.getLocalizacaoDestino() : transferencia.getLocalizacaoDestino();

			if (unidadeDestino != null) {
				item.setUnidadeResponsavel(unidadeDestino);
			}
			if (localizacaoDestino != null) {
				item.setLocalizacao(localizacaoDestino);
			}
			if (itemTransferencia.getPapel() == PapelItemTransferencia.RECOLHIDO) {
				item.setStatus(itemTransferencia.getStatusFinalItem() != null ? itemTransferencia.getStatusFinalItem() : StatusItem.REGISTRADO);
			} else if (transferencia.getTipo() == TipoTransferencia.MANUTENCAO_ENVIO) {
				item.setStatus(StatusItem.MANUTENCAO);
			} else {
				item.setStatus(StatusItem.ATIVO);
			}
			itemRepository.save(item);

			ItemMovementHistory historico = new ItemMovementHistory();
			historico.setItem(item);
			historico.setPreviousOwner(responsavelAnterior);
			historico.setPreviousUnitLocation(localizacaoAnterior);
			historico.setNewOwner(item.getUnidadeResponsavel().getNome());
			historico.setNewUnitLocation(item.getLocalizacao() != null ? item.getLocalizacao().getNome() : null);
			historico.setMovementType(substituicao ? "Substituição" : "Transferência");
			historico.setObservacao(observacaoDaSubstituicao(transferencia, itemTransferencia));
			historico.setNameUser(responsavel.getName() + " " + responsavel.getLastName());
			historico.setRegistrationUser(responsavel.getRegistrationNumber());
			historico.setMovementDateTime(LocalDateTime.now());
			historicoRepository.save(historico);
		}

		transferencia.setStatus(StatusTransferencia.RECEBIDA);
		transferencia.setResponsavelRecebimento(responsavel);
		transferencia.setDataRecebimento(LocalDateTime.now());

		Transferencia salva = repository.save(transferencia);

		auditoriaService.registrar("Transferencia", salva.getId(), AcaoAuditoria.TRANSFERENCIA, responsavel,
				StatusTransferencia.EM_TRANSITO.name(), StatusTransferencia.RECEBIDA.name(), "Transferência recebida");

		if (salva.getChamado() != null) {
			chamadoService.anotar(salva.getChamado(), nome(responsavel) + " confirmou o recebimento da transferência #" + salva.getId() + ".", responsavel);
		}


		return salva;
	}

	@Transactional
	public Transferencia cancelar(Long id, String motivoCancelamento, Users ator) {
		Transferencia transferencia = buscarOuFalhar(id);
		StatusTransferencia statusAnterior = transferencia.getStatus();

		if (!STATUS_TRANSFERENCIA_ABERTA.contains(transferencia.getStatus())) {
			throw new RuntimeException("Transferência não pode ser cancelada no status atual: " + transferencia.getStatus());
		}

		if (transferencia.getStatus() == StatusTransferencia.EM_TRANSITO) {
			for (ItemTransferencia itemTransferencia : transferencia.getItens()) {
				Item item = itemTransferencia.getItem();
				item.setStatus(StatusItem.ATIVO);
				itemRepository.save(item);
			}
		}

		transferencia.setStatus(StatusTransferencia.CANCELADA);
		transferencia.setMotivoCancelamento(motivoCancelamento);
		transferencia.setDataCancelamento(LocalDateTime.now());

		Transferencia salva = repository.save(transferencia);

		auditoriaService.registrar("Transferencia", salva.getId(), AcaoAuditoria.MUDANCA_STATUS, ator,
				statusAnterior.name(), StatusTransferencia.CANCELADA.name(), "Transferência cancelada: " + motivoCancelamento);


		return salva;
	}

	public Transferencia buscar(Long id) {
		return buscarOuFalhar(id);
	}

	public List<Transferencia> listar() {
		return repository.findAll();
	}

	/** Mais recentes primeiro; página começa em 1, tamanho máximo 200. */
	public Page<Transferencia> paginar(int pagina, int tamanho, TipoTransferencia tipo) {
		PageRequest pageable = PageRequest.of(Math.max(0, pagina - 1), Math.min(Math.max(tamanho, 1), 200),
				Sort.by(Sort.Direction.DESC, "id"));
		return tipo == null ? repository.findAll(pageable) : repository.findByTipo(tipo, pageable);
	}

	/** Cria o vínculo do item com a transferência, validando que ele pode ser movimentado. */
	private ItemTransferencia novoItem(Transferencia transferencia, Long itemId, PapelItemTransferencia papel,
			UnidadeOrganizacional unidadeDestino, Localizacao localizacaoDestino) {
		Item item = itemRepository.findById(itemId)
				.orElseThrow(() -> new RuntimeException("Item não encontrado: " + itemId));

		if (item.getStatus() == StatusItem.BAIXADO) {
			throw new RuntimeException("Item baixado não pode ser transferido: " + item.getPatrimonio());
		}

		if (itemTransferenciaRepository.existsByItem_IdAndTransferencia_StatusIn(itemId, STATUS_TRANSFERENCIA_ABERTA)) {
			throw new RuntimeException("Item já possui uma transferência em aberto: " + item.getPatrimonio());
		}

		ItemTransferencia itemTransferencia = new ItemTransferencia();
		itemTransferencia.setTransferencia(transferencia);
		itemTransferencia.setItem(item);
		itemTransferencia.setPapel(papel);
		itemTransferencia.setUnidadeOrigem(item.getUnidadeResponsavel());
		itemTransferencia.setLocalizacaoOrigem(item.getLocalizacao());
		itemTransferencia.setUnidadeDestino(unidadeDestino);
		itemTransferencia.setLocalizacaoDestino(localizacaoDestino);
		return itemTransferencia;
	}

	private UnidadeOrganizacional unidadeDoDestino(Long id) {
		return id == null ? null : unidadeRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Unidade de destino do item recolhido não encontrada"));
	}

	private Localizacao localizacaoDoDestino(Long id) {
		return id == null ? null : localizacaoRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Localização de destino do item recolhido não encontrada"));
	}

	/** Em uma substituição, o histórico registra quem substitui quem. */
	private static String observacaoDaSubstituicao(Transferencia transferencia, ItemTransferencia itemTransferencia) {
		if (itemTransferencia.getPapel() == PapelItemTransferencia.ENTREGUE && itemTransferencia.getSubstitui() != null) {
			return "substitui " + itemTransferencia.getSubstitui().getItem().getPatrimonio();
		}
		if (itemTransferencia.getPapel() == PapelItemTransferencia.RECOLHIDO) {
			return transferencia.getItens().stream()
					.filter(it -> it.getSubstitui() == itemTransferencia)
					.findFirst()
					.map(it -> "substituído por " + it.getItem().getPatrimonio())
					.orElse(null);
		}
		return null;
	}

	private static String descricaoParte(ParteTermo parte) {
		return parte == ParteTermo.RECEBEDOR_ENTREGA ? "recebimento" : "recolhimento";
	}

	private static String nome(Users user) {
		return user.getName() + " " + user.getLastName();
	}

	private Transferencia buscarOuFalhar(Long id) {
		return repository.findById(id).orElseThrow(() -> new RuntimeException("Transferência não encontrada"));
	}

	private void exigirStatus(Transferencia transferencia, StatusTransferencia statusEsperado) {
		if (transferencia.getStatus() != statusEsperado) {
			throw new RuntimeException(
					"Transição inválida: transferência está em " + transferencia.getStatus() + ", esperado " + statusEsperado);
		}
	}
}
