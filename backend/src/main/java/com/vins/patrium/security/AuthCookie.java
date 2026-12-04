package com.vins.patrium.security;

import org.springframework.http.ResponseCookie;

/**
 * Centraliza a construção do cookie de sessão (httpOnly) para que login, renovação
 * (TokenFilter) e logout usem sempre os mesmos atributos. O token nunca é exposto a
 * JavaScript: front-end e back-end estão no mesmo domínio em produção (reverse proxy),
 * então SameSite=Lax é suficiente e dispensa HTTPS obrigatório em desenvolvimento.
 */
public final class AuthCookie {

    public static final String NOME = "patrium_token";

    private AuthCookie() {
    }

    public static ResponseCookie build(String token, boolean secure) {
        return ResponseCookie.from(NOME, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(JwtConfig.TOKEN_EXPIRACAO / 1000)
                .build();
    }

    public static ResponseCookie clear(boolean secure) {
        return ResponseCookie.from(NOME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
    }
}
