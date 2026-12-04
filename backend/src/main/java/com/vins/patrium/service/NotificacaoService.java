package com.vins.patrium.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.vins.patrium.dto.resposta.NotificacaoRespostaDTO;
import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.ComentarioChamado;
import com.vins.patrium.entity.Item;
import com.vins.patrium.entity.PrioridadeChamado;
import com.vins.patrium.entity.StatusChamado;
import com.vins.patrium.entity.StatusTransferencia;
import com.vins.patrium.entity.Transferencia;
import com.vins.patrium.entity.UserRole;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.ChamadoRepository;
import com.vins.patrium.repository.ComentarioChamadoRepository;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.repository.TransferenciaRepository;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.security.PermissaoService;

import lombok.AllArgsConstructor;

/**
 * Notificações calculadas na hora a partir do estado atual (não são armazenadas): somem
 * sozinhas quando a pendência é resolvida. O que cada usuário vê depende do papel e das
 * permissões dele.
 */
@Service
@AllArgsConstructor
public class NotificacaoService {

	private static final int LIMITE = 30;
	private static final int DIAS_ATUALIZACOES_CLIENTE = 30;
	private static final List<StatusChamado> EM_ABERTO = List.of(StatusChamado.ABERTO, StatusChamado.REABERTO,
			StatusChamado.EM_ANDAMENTO, StatusChamado.AGUARDANDO);

	private ChamadoRepository chamadoRepository;
	private ComentarioChamadoRepository comentarioRepository;
	private TransferenciaRepository transferenciaRepository;
	private ItemRepository itemRepository;
	private PermissaoService permissaoService;

	public List<NotificacaoRespostaDTO> para(Users user) {
		List<Notificacao> lista = new ArrayList<>();

		if (user.getUserRole() == UserRole.USER) {
			atualizacoesDosMeusChamados(user, lista);
		} else {
			Set<String> autorizacoes = permissaoService.autorizacoesDe(user.getUserRole());
			if (autorizacoes.contains(Autorizacoes.CHAMADO_UPDATE)) {
				chamadosUrgentesSemResponsavel(lista);
				chamadosAtribuidosAMim(user, lista);
			}
			if (autorizacoes.contains(Autorizacoes.TRANSFERENCIA_APROVAR)) {
				transferenciasAguardandoAprovacao(lista);
			}
			if (autorizacoes.contains(Autorizacoes.TRANSFERENCIA_RECEBER)) {
				transferenciasEmTransito(lista);
			}
			if (autorizacoes.contains(Autorizacoes.ITEM_UPDATE)) {
				emprestimosVencidos(lista);
			}
		}

		return lista.stream()
				.sorted(Comparator.comparing(Notificacao::dataHora).reversed())
				.limit(LIMITE)
				.map(n -> new NotificacaoRespostaDTO(n.id, n.variante, n.titulo, n.descricao, n.link, n.dataHora.toString()))
				.toList();
	}

	private void atualizacoesDosMeusChamados(Users user, List<Notificacao> lista) {
		LocalDateTime desde = LocalDateTime.now().minusDays(DIAS_ATUALIZACOES_CLIENTE);
		for (ComentarioChamado c : comentarioRepository.atualizacoesDeTerceiros(user.getId(), desde)) {
			Chamado chamado = c.getChamado();
			lista.add(new Notificacao("comentario-" + c.getId(), "info",
					"Atualização no chamado #" + chamado.getId(),
					resumo(c.getAutor().getName() + ": " + c.getTexto()), "/chamados/" + chamado.getId(), c.getDataHora()));
		}
	}

	private void chamadosUrgentesSemResponsavel(List<Notificacao> lista) {
		for (Chamado c : chamadoRepository.findByResponsavelIsNullAndStatusInAndPrioridadeIn(
				List.of(StatusChamado.ABERTO, StatusChamado.REABERTO), List.of(PrioridadeChamado.ALTA, PrioridadeChamado.CRITICA))) {
			boolean critico = c.getPrioridade() == PrioridadeChamado.CRITICA;
			lista.add(new Notificacao("chamado-sem-responsavel-" + c.getId(), critico ? "error" : "warning",
					"Chamado #" + c.getId() + (critico ? " crítico" : " de prioridade alta") + " sem responsável",
					resumo(c.getTitulo()), "/chamados/" + c.getId(), c.getDataAbertura()));
		}
	}

	private void chamadosAtribuidosAMim(Users user, List<Notificacao> lista) {
		for (Chamado c : chamadoRepository.findByResponsavelIdAndStatusIn(user.getId(), EM_ABERTO)) {
			lista.add(new Notificacao("chamado-atribuido-" + c.getId(), "info",
					"Chamado #" + c.getId() + " atribuído a você", resumo(c.getTitulo()), "/chamados/" + c.getId(),
					c.getDataAbertura()));
		}
	}

	private void transferenciasAguardandoAprovacao(List<Notificacao> lista) {
		for (Transferencia t : transferenciaRepository.findByStatusIn(List.of(StatusTransferencia.SOLICITADA))) {
			lista.add(new Notificacao("transferencia-aprovacao-" + t.getId(), "warning",
					"Transferência #" + t.getId() + " aguardando aprovação",
					t.getItens().size() + " item(ns)" + (t.getUnidadeDestino() != null ? " para " + t.getUnidadeDestino().getNome() : ""),
					"/transferencias/" + t.getId(), t.getDataSolicitacao()));
		}
	}

	private void transferenciasEmTransito(List<Notificacao> lista) {
		for (Transferencia t : transferenciaRepository.findByStatusIn(List.of(StatusTransferencia.EM_TRANSITO))) {
			lista.add(new Notificacao("transferencia-transito-" + t.getId(), "info",
					"Transferência #" + t.getId() + " em trânsito",
					"Aguardando o termo assinado e a confirmação do recebimento",
					"/transferencias/" + t.getId(), t.getDataEnvio() != null ? t.getDataEnvio() : t.getDataSolicitacao()));
		}
	}

	private void emprestimosVencidos(List<Notificacao> lista) {
		for (Item i : itemRepository.findByResponsavelAtualIsNotNullAndEmprestimoDevolucaoPrevistaBefore(LocalDate.now())) {
			lista.add(new Notificacao("emprestimo-vencido-" + i.getId(), "error",
					"Empréstimo vencido: " + i.getPatrimonio(),
					"Com " + i.getResponsavelAtual() + " — devolução prevista para "
							+ i.getEmprestimoDevolucaoPrevista().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),
					"/inventario/" + i.getPatrimonio(), i.getEmprestimoDevolucaoPrevista().atStartOfDay()));
		}
	}

	private static String resumo(String texto) {
		if (texto == null) {
			return null;
		}
		return texto.length() > 120 ? texto.substring(0, 117) + "..." : texto;
	}

	private record Notificacao(String id, String variante, String titulo, String descricao, String link,
			LocalDateTime dataHora) {
	}
}
