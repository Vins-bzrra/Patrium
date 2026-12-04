package com.vins.patrium.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.vins.patrium.dto.AssinaturaDTO;
import com.vins.patrium.dto.CancelamentoTransferenciaDTO;
import com.vins.patrium.dto.TransferenciaCreateDTO;
import com.vins.patrium.dto.resposta.MontadorResposta;
import com.vins.patrium.dto.resposta.PaginaRespostaDTO;
import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.DocumentoTransferencia;
import com.vins.patrium.dto.resposta.DocumentoTransferenciaRespostaDTO;
import com.vins.patrium.entity.ParteTermo;
import com.vins.patrium.entity.TipoTransferencia;
import com.vins.patrium.entity.Transferencia;
import com.vins.patrium.entity.UserRole;
import com.vins.patrium.entity.Users;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.service.ChamadoService;
import com.vins.patrium.service.TransferenciaDocumentoService;
import com.vins.patrium.service.TransferenciaService;
import com.vins.patrium.service.UsersService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/transferencia")
@AllArgsConstructor
public class TransferenciaController {

	private TransferenciaService service;
	private TransferenciaDocumentoService documentoService;
	private UsersService userService;
	private MontadorResposta montador;

	@PostMapping
	@PreAuthorize("hasAuthority('" + Autorizacoes.TRANSFERENCIA_CREATE + "')")
	public ResponseEntity<?> criar(@RequestBody TransferenciaCreateDTO dto, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.transferencia(service.criar(dto, user)));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao criar transferência: " + e.getMessage());
		}
	}

	@GetMapping("/{id}")
	public ResponseEntity<?> buscar(@PathVariable Long id) {
		try {
			return ResponseEntity.ok(montador.transferencia(service.buscar(id)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
		}
	}

	@GetMapping
	public ResponseEntity<?> listar() {
		return ResponseEntity.ok(montador.transferencias(service.listar()));
	}

	@GetMapping("/pagina")
	public ResponseEntity<?> pagina(@RequestParam(value = "page", defaultValue = "1") int page,
			@RequestParam(value = "size", defaultValue = "25") int size,
			@RequestParam(value = "tipo", required = false) TipoTransferencia tipo) {
		Page<Transferencia> resultado = service.paginar(page, size, tipo);
		return ResponseEntity.ok(new PaginaRespostaDTO<>(montador.transferencias(resultado.getContent()), page,
				resultado.getSize(), resultado.getTotalElements(), Math.max(1, resultado.getTotalPages()),
				resultado.getTotalElements()));
	}

	@PostMapping("/{id}/aprovar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.TRANSFERENCIA_APROVAR + "')")
	public ResponseEntity<?> aprovar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.transferencia(service.aprovar(id, user)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/recusar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.TRANSFERENCIA_APROVAR + "')")
	public ResponseEntity<?> recusar(@PathVariable Long id, @RequestBody CancelamentoTransferenciaDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.transferencia(service.recusar(id, dto.getMotivo(), user)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/enviar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.TRANSFERENCIA_ENVIAR + "')")
	public ResponseEntity<?> enviar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.transferencia(service.enviar(id, user)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/receber")
	@PreAuthorize("hasAuthority('" + Autorizacoes.TRANSFERENCIA_RECEBER + "')")
	public ResponseEntity<?> receber(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.transferencia(service.receber(id, user)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/cancelar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.TRANSFERENCIA_CANCELAR + "')")
	public ResponseEntity<?> cancelar(@PathVariable Long id, @RequestBody CancelamentoTransferenciaDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.transferencia(service.cancelar(id, dto.getMotivo(), user)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/documento/gerar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.TRANSFERENCIA_RECEBER + "')")
	public ResponseEntity<?> gerarDocumento(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			documentoService.gerar(id, user);
			return ResponseEntity.ok(montador.transferencia(service.buscar(id)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping(path = "/{id}/documento/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@PreAuthorize("hasAuthority('" + Autorizacoes.TRANSFERENCIA_RECEBER + "')")
	public ResponseEntity<?> enviarDocumento(@PathVariable Long id, @RequestParam("arquivos") List<MultipartFile> arquivos,
			@RequestParam(defaultValue = "RECEBEDOR_ENTREGA") ParteTermo parte, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			documentoService.enviarArquivos(id, parte, arquivos, user);
			return ResponseEntity.ok(montador.transferencia(service.buscar(id)));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	/**
	 * Sem {@code @PreAuthorize}: a regra é mais fina que uma única permissão — equipe interna com
	 * {@code TRANSFERENCIA_RECEBER} reautentica quem recebe; cliente externo (USER) só pode
	 * assinar em nome dele mesmo, e isso é verificado dentro do service.
	 */
	@PostMapping("/{id}/documento/assinar")
	public ResponseEntity<?> assinarDocumento(@PathVariable Long id, @RequestBody AssinaturaDTO dto,
			@RequestParam(defaultValue = "RECEBEDOR_ENTREGA") ParteTermo parte, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			documentoService.assinar(id, parte, dto.getMatricula(), dto.getSenha(), user);
			return ResponseEntity.ok(montador.transferencia(service.buscar(id)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	/**
	 * Todos os termos da transferência (um por parte). Cliente externo vê só o termo de recebimento,
	 * e somente de transferências abertas a partir dos próprios chamados.
	 */
	@GetMapping("/{id}/termos")
	public ResponseEntity<?> termos(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			Transferencia transferencia = service.buscar(id);
			Chamado chamado = transferencia.getChamado();
			if (user.getUserRole() == UserRole.USER && (chamado == null || !ChamadoService.podeVer(chamado, user))) {
				throw new RuntimeException("Esta transferência não possui termos.");
			}
			List<DocumentoTransferenciaRespostaDTO> termos = documentoService.metadados(List.of(id)).getOrDefault(id, List.of());
			if (user.getUserRole() == UserRole.USER) {
				termos = termos.stream().filter(d -> ParteTermo.RECEBEDOR_ENTREGA.name().equals(d.getParte())).toList();
			}
			return ResponseEntity.ok(termos);
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
		}
	}

	@GetMapping("/{id}/documento")
	public ResponseEntity<?> documento(@PathVariable Long id, @RequestParam(defaultValue = "RECEBEDOR_ENTREGA") ParteTermo parte,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			DocumentoTransferencia documento = documentoService.buscarDocumento(id, parte);
			// Usuário externo só baixa o termo de recebimento dos itens da própria unidade, de transferências
			// abertas a partir dos próprios chamados. O termo de recolhimento nunca é mostrado a ele.
			Chamado chamado = documento.getTransferencia().getChamado();
			boolean daSuaUnidade = user.getUnidade() != null && documento.getUnidadeSignataria() != null
					&& user.getUnidade().getId().equals(documento.getUnidadeSignataria().getId());
			if (user.getUserRole() == UserRole.USER && (chamado == null || !ChamadoService.podeVer(chamado, user)
					|| parte != ParteTermo.RECEBEDOR_ENTREGA || !daSuaUnidade)) {
				throw new RuntimeException("Esta transferência não possui documento.");
			}

			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_PDF);
			headers.setContentDisposition(ContentDisposition.inline().filename(documento.getNomeArquivo()).build());

			return ResponseEntity.ok().headers(headers).body(documento.getConteudo());
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
		}
	}
}
