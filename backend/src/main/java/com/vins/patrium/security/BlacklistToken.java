package com.vins.patrium.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.exceptions.JWTDecodeException;
import com.vins.patrium.entity.TokenRevogado;
import com.vins.patrium.repository.TokenRevogadoRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HexFormat;

/**
 * Tokens invalidados no logout, persistidos em banco para que o logout continue valendo
 * após um restart. Cada registro só precisa durar até o token deixar de ser aceito
 * (expiração + janela de renovação do TokenFilter); depois disso é apagado.
 */
@Component
public class BlacklistToken {

    /** Mesma janela em que o TokenFilter ainda renova um token expirado. */
    private static final long JANELA_RENOVACAO_MS = 3 * 60_000L;

    private final TokenRevogadoRepository repository;

    public BlacklistToken(TokenRevogadoRepository repository) {
        this.repository = repository;
    }

    public void invalidateToken(String token) {
        String jwt = semPrefixo(token);
        repository.save(new TokenRevogado(hash(jwt), expiracao(jwt)));
    }

    public boolean isTokenInvalidated(String token) {
        return repository.existsById(hash(semPrefixo(token)));
    }

    @Scheduled(fixedDelay = 60 * 60_000L)
    @Transactional
    public void removerExpirados() {
        repository.deleteExpirados(LocalDateTime.now());
    }

    private static String semPrefixo(String token) {
        return token.startsWith("Bearer ") ? token.substring("Bearer ".length()) : token;
    }

    private static LocalDateTime expiracao(String jwt) {
        Date expiraEm;
        try {
            expiraEm = JWT.decode(jwt).getExpiresAt();
        } catch (JWTDecodeException e) {
            expiraEm = null;
        }
        long base = expiraEm != null ? expiraEm.getTime() : System.currentTimeMillis() + JwtConfig.TOKEN_EXPIRACAO;
        return LocalDateTime.ofInstant(new Date(base + JANELA_RENOVACAO_MS).toInstant(), ZoneId.systemDefault());
    }

    private static String hash(String jwt) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(jwt.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
