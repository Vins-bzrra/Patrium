package com.vins.patrium.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.thymeleaf.TemplateEngine;

import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.DocumentoTransferencia;
import com.vins.patrium.entity.OrigemDocumento;
import com.vins.patrium.entity.ParteTermo;
import com.vins.patrium.entity.StatusTransferencia;
import com.vins.patrium.entity.TipoTransferencia;
import com.vins.patrium.entity.Transferencia;
import com.vins.patrium.entity.UnidadeOrganizacional;
import com.vins.patrium.entity.UserRole;
import com.vins.patrium.entity.Users;
import com.vins.patrium.infraestrutura.pdf.GeradorPdf;
import com.vins.patrium.repository.DocumentoTransferenciaRepository;
import com.vins.patrium.repository.TransferenciaRepository;
import com.vins.patrium.repository.UsersRepository;

@ExtendWith(MockitoExtension.class)
class TransferenciaDocumentoServiceTest {

	@Mock private TransferenciaRepository transferenciaRepository;
	@Mock private DocumentoTransferenciaRepository repository;
	@Mock private AuditoriaService auditoriaService;
	@Mock private TemplateEngine templateEngine;
	@Mock private GeradorPdf geradorPdf;
	@Mock private ParametroService parametroService;
	@Mock private UsersRepository usersRepository;
	@Mock private PasswordEncoder passwordEncoder;
	@Mock private ChamadoService chamadoService;

	private TransferenciaDocumentoService service;

	@BeforeEach
	void setUp() {
		service = new TransferenciaDocumentoService(transferenciaRepository, repository, auditoriaService, templateEngine,
				geradorPdf, parametroService, usersRepository, passwordEncoder, chamadoService);
	}

	@Test
	void transferenciaInternaNaoExigeTermoPorPadrao() {
		when(parametroService.flag(ParametroService.TRANSFERENCIA_EXIGE_TERMO_INTERNA, false)).thenReturn(false);

		assertThat(service.partesExigidas(transferencia(TipoTransferencia.INTERNA, unidade(1L), null))).isEmpty();
	}

	@Test
	void transferenciaInternaExigeTermoQuandoParametroLigado() {
		when(parametroService.flag(ParametroService.TRANSFERENCIA_EXIGE_TERMO_INTERNA, false)).thenReturn(true);

		assertThat(service.partesExigidas(transferencia(TipoTransferencia.INTERNA, unidade(1L), null)))
				.containsExactly(ParteTermo.RECEBEDOR_ENTREGA);
	}

	@Test
	void clienteExternoNaoAssinaTermoDeOutraUnidade() {
		Transferencia transferencia = transferenciaComChamado(TipoTransferencia.ENTRE_UNIDADES, unidade(1L));
		Users externo = usuarioExterno(unidade(2L));
		DocumentoTransferencia documento = termo(transferencia, ParteTermo.RECEBEDOR_ENTREGA, unidade(1L));
		when(transferenciaRepository.findById(10L)).thenReturn(Optional.of(transferencia));
		when(repository.findByTransferenciaIdAndParte(10L, ParteTermo.RECEBEDOR_ENTREGA)).thenReturn(Optional.of(documento));

		assertThatThrownBy(() -> service.assinar(10L, ParteTermo.RECEBEDOR_ENTREGA, null, null, externo))
				.hasMessage("Você não pode assinar esta transferência.");
	}

	@Test
	void clienteExternoNaoAssinaTermoDeRecolhimento() {
		Transferencia transferencia = transferenciaComChamado(TipoTransferencia.SUBSTITUICAO, unidade(1L));
		Users externo = usuarioExterno(unidade(1L));
		DocumentoTransferencia documento = termo(transferencia, ParteTermo.RECEBEDOR_RECOLHIMENTO, unidade(1L));
		when(transferenciaRepository.findById(10L)).thenReturn(Optional.of(transferencia));
		when(repository.findByTransferenciaIdAndParte(10L, ParteTermo.RECEBEDOR_RECOLHIMENTO)).thenReturn(Optional.of(documento));

		assertThatThrownBy(() -> service.assinar(10L, ParteTermo.RECEBEDOR_RECOLHIMENTO, null, null, externo))
				.hasMessage("Você não pode assinar esta transferência.");
	}

	@Test
	void solicitanteNaoAssinaORecebimentoDeTransferenciaEntreUnidades() {
		Users solicitante = usuarioInterno(7L);
		Transferencia transferencia = transferencia(TipoTransferencia.ENTRE_UNIDADES, unidade(1L), solicitante);
		transferencia.setStatus(StatusTransferencia.EM_TRANSITO);
		DocumentoTransferencia documento = termo(transferencia, ParteTermo.RECEBEDOR_ENTREGA, unidade(1L));
		when(transferenciaRepository.findById(10L)).thenReturn(Optional.of(transferencia));
		when(repository.findByTransferenciaIdAndParte(10L, ParteTermo.RECEBEDOR_ENTREGA)).thenReturn(Optional.of(documento));
		when(usersRepository.findByRegistrationNumber("op007")).thenReturn(Optional.of(solicitante));
		when(passwordEncoder.matches(any(), any())).thenReturn(true);
		when(parametroService.flag(ParametroService.TRANSFERENCIA_SEGREGA_SOLICITANTE, true)).thenReturn(true);

		assertThatThrownBy(() -> service.assinar(10L, ParteTermo.RECEBEDOR_ENTREGA, "op007", "senha", usuarioInterno(99L)))
				.hasMessage("Quem solicitou a transferência entre unidades não pode assinar o recebimento dela.");
	}

	@Test
	void internoDeOutraUnidadeNaoAssinaORecebimento() {
		Transferencia transferencia = transferencia(TipoTransferencia.ENTRE_UNIDADES, unidade(1L), usuarioInterno(7L));
		transferencia.setStatus(StatusTransferencia.EM_TRANSITO);
		DocumentoTransferencia documento = termo(transferencia, ParteTermo.RECEBEDOR_ENTREGA, unidade(1L));
		Users semUnidade = usuarioInterno(8L);
		when(transferenciaRepository.findById(10L)).thenReturn(Optional.of(transferencia));
		when(repository.findByTransferenciaIdAndParte(10L, ParteTermo.RECEBEDOR_ENTREGA)).thenReturn(Optional.of(documento));
		when(usersRepository.findByRegistrationNumber("op008")).thenReturn(Optional.of(semUnidade));
		when(passwordEncoder.matches(any(), any())).thenReturn(true);
		when(parametroService.flag(ParametroService.TRANSFERENCIA_SEGREGA_SOLICITANTE, true)).thenReturn(true);

		assertThatThrownBy(() -> service.assinar(10L, ParteTermo.RECEBEDOR_ENTREGA, "op008", "senha", usuarioInterno(99L)))
				.hasMessageStartingWith("Quem assina precisa pertencer à unidade");
	}

	private static Transferencia transferencia(TipoTransferencia tipo, UnidadeOrganizacional destino, Users solicitante) {
		Transferencia t = new Transferencia();
		t.setId(10L);
		t.setTipo(tipo);
		t.setUnidadeDestino(destino);
		t.setSolicitante(solicitante);
		return t;
	}

	private static Transferencia transferenciaComChamado(TipoTransferencia tipo, UnidadeOrganizacional destino) {
		Transferencia t = transferencia(tipo, destino, usuarioExterno(destino));
		t.setStatus(StatusTransferencia.EM_TRANSITO);
		Chamado chamado = new Chamado();
		chamado.setSolicitante(t.getSolicitante());
		t.setChamado(chamado);
		return t;
	}

	private static DocumentoTransferencia termo(Transferencia t, ParteTermo parte, UnidadeOrganizacional signataria) {
		DocumentoTransferencia d = new DocumentoTransferencia();
		d.setTransferencia(t);
		d.setParte(parte);
		d.setOrigem(OrigemDocumento.GERADO);
		d.setUnidadeSignataria(signataria);
		return d;
	}

	private static UnidadeOrganizacional unidade(Long id) {
		UnidadeOrganizacional u = new UnidadeOrganizacional();
		u.setId(id);
		return u;
	}

	private static Users usuarioExterno(UnidadeOrganizacional unidade) {
		Users u = new Users();
		u.setId(unidade.getId() * 100);
		u.setUserRole(UserRole.USER);
		u.setUnidade(unidade);
		return u;
	}

	private static Users usuarioInterno(Long id) {
		Users u = new Users();
		u.setId(id);
		u.setUserRole(UserRole.OPERATOR);
		return u;
	}
}
