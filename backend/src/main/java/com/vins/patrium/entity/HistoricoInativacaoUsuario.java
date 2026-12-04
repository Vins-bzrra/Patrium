package com.vins.patrium.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "historico_inativacao_usuario")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class HistoricoInativacaoUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String nomeUsuarioInativado;

	@Column(nullable = false)
	private String sobrenomeUsuarioInativado;

	@Column(nullable = false)
	private String matriculaUsuarioInativado;

	@Column(nullable = false)
	private String matriculaResponsavel;

	@Column
	private String motivo;

	@Column(nullable = false)
	private LocalDateTime dataHora;

}
