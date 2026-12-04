package com.vins.patrium.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UserRegisterDTO {
	private String name;
	private String lastName;
	private String registrationNumber;
	private String password;
	private String userRole;
	private Long unidadeId;
	private String email;
	private String telefone;
}
