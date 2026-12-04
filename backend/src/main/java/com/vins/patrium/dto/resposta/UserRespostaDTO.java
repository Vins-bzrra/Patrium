package com.vins.patrium.dto.resposta;

import java.util.List;

import com.vins.patrium.entity.Users;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UserRespostaDTO {

	private Long id;
	private String name;
	private String lastName;
	private String registrationNumber;
	private String userRole;
	private String status;
	private String createdAt;
	private Long unidadeId;
	private String unidadeNome;
	private String email;
	private String telefone;
	/** Módulos habilitados para o papel do usuário (só preenchido em /users/me). */
	private List<String> modulos;

	public static UserRespostaDTO de(Users user) {
		return de(user, null);
	}

	public static UserRespostaDTO de(Users user, List<String> modulos) {
		return new UserRespostaDTO(user.getId(), user.getName(), user.getLastName(), user.getRegistrationNumber(),
				user.getUserRole().name(), user.getStatus().name(),
				user.getCreatedAt() != null ? user.getCreatedAt().toString() : null,
				user.getUnidade() != null ? user.getUnidade().getId() : null,
				user.getUnidade() != null ? user.getUnidade().getNome() : null, user.getEmail(), user.getTelefone(), modulos);
	}
}
