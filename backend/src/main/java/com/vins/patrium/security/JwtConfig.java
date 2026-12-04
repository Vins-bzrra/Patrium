package com.vins.patrium.security;

import com.auth0.jwt.algorithms.Algorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtConfig {

	public static final int TOKEN_EXPIRACAO = 600_000;

	private final Algorithm algoritmo;

	public JwtConfig(@Value("${patrium.jwt.secret}") String segredo) {
		this.algoritmo = Algorithm.HMAC512(segredo);
	}

	public Algorithm algoritmo() {
		return algoritmo;
	}
}
