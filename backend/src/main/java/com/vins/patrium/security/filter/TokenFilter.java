package com.vins.patrium.security.filter;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.vins.patrium.entity.StatusUsuario;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.UsersRepository;
import com.vins.patrium.security.AuthCookie;
import com.vins.patrium.security.BlacklistToken;
import com.vins.patrium.security.JwtConfig;
import com.vins.patrium.security.PermissaoService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Único ponto de validação de JWT da aplicação: verifica assinatura/expiração e carrega as
 * permissões reais do usuário (a partir do papel dele) para que @PreAuthorize funcione.
 * Não depende de AuthenticationManager/UserDetailsService porque o login (UsersService)
 * também não passa por eles — evita manter dois mecanismos de autenticação paralelos.
 */
public class TokenFilter extends OncePerRequestFilter {
    public static final String HEADER_ATRIBUTO = "Authorization";
    public static final String ATRIBUTO_PREFIXO = "Bearer ";

    private final BlacklistToken blacklistToken;
    private final UsersRepository usersRepository;
    private final PermissaoService permissaoService;
    private final boolean cookieSecure;
    private final JwtConfig jwtConfig;

    public TokenFilter(BlacklistToken blacklistToken, UsersRepository usersRepository, PermissaoService permissaoService,
            boolean cookieSecure, JwtConfig jwtConfig) {
        this.blacklistToken = blacklistToken;
        this.usersRepository = usersRepository;
        this.permissaoService = permissaoService;
        this.cookieSecure = cookieSecure;
        this.jwtConfig = jwtConfig;
    }

    private static String cookieValue(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            if (AuthCookie.NOME.equals(c.getName())) return c.getValue();
        }
        return null;
    }

    /** Sintetiza o header Authorization a partir do cookie para que os controllers existentes
     * (todos declarados com @RequestHeader("Authorization")) continuem funcionando sem alterações. */
    private static HttpServletRequest withAuthorizationHeader(HttpServletRequest request, String headerValue) {
        return new HttpServletRequestWrapper(request) {
            @Override
            public String getHeader(String name) {
                if (name.equalsIgnoreCase(HEADER_ATRIBUTO)) return headerValue;
                return super.getHeader(name);
            }

            @Override
            public Enumeration<String> getHeaders(String name) {
                if (name.equalsIgnoreCase(HEADER_ATRIBUTO)) return Collections.enumeration(List.of(headerValue));
                return super.getHeaders(name);
            }
        };
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        String atributo = request.getHeader(HEADER_ATRIBUTO);
        HttpServletRequest workingRequest = request;

        // O token nunca fica acessível a JavaScript (ver AuthCookie); navegadores o enviam
        // sozinhos via cookie httpOnly. O header Authorization continua suportado para
        // integrações que não sejam o navegador (ex.: chamadas server-to-server/testes).
        if (atributo == null) {
            String fromCookie = cookieValue(request);
            if (fromCookie != null) {
                atributo = ATRIBUTO_PREFIXO + fromCookie;
                workingRequest = withAuthorizationHeader(request, atributo);
            }
        }

        if (atributo == null) {
            chain.doFilter(request, response);
            return;
        }

        if (!atributo.startsWith(ATRIBUTO_PREFIXO)) {
            chain.doFilter(request, response);
            return;
        }

        if (blacklistToken.isTokenInvalidated(atributo)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String token = atributo.replace(ATRIBUTO_PREFIXO, "");

        try {
            DecodedJWT validToken = JWT.require(jwtConfig.algoritmo()).build().verify(token);
            UsernamePasswordAuthenticationToken authenticationToken = getAuthenticationToken(token);

            // Renovação deslizante: se o token ainda é válido mas está perto de expirar, emite um
            // novo antes que isso aconteça. Sem isso, a sessão só era renovada DEPOIS de já ter
            // expirado (e só dentro de uma janela de 3 min), então qualquer pausa do usuário maior
            // que esse intervalo já causava logout — mesmo com poucos minutos de uso contínuo.
            long msUntilExpiration = validToken.getExpiresAt().getTime() - System.currentTimeMillis();
            if (msUntilExpiration < JwtConfig.TOKEN_EXPIRACAO / 2) {
                String renewedToken = JWT.create().withSubject(validToken.getSubject())
                        .withExpiresAt(new Date(System.currentTimeMillis() + JwtConfig.TOKEN_EXPIRACAO))
                        .sign(jwtConfig.algoritmo());
                response.setHeader("NewToken", renewedToken);
                response.addHeader(HttpHeaders.SET_COOKIE, AuthCookie.build(renewedToken, cookieSecure).toString());
                workingRequest = withAuthorizationHeader(request, ATRIBUTO_PREFIXO + renewedToken);
            }

            SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            chain.doFilter(workingRequest, response);
        } catch (TokenExpiredException e) {
            DecodedJWT expiredToken = JWT.decode(token);
            String userId = expiredToken.getSubject();

            Date expirationDate = expiredToken.getExpiresAt();
            Date currentDate = new Date();
            long timeDifferenceMinutes = TimeUnit.MILLISECONDS
                    .toMinutes(currentDate.getTime() - expirationDate.getTime());
            if (timeDifferenceMinutes <= 3) {

                String newToken = JWT.create().withSubject(userId)
                        .withExpiresAt(new Date(System.currentTimeMillis() + JwtConfig.TOKEN_EXPIRACAO))
                        .sign(jwtConfig.algoritmo());

                response.setHeader("NewToken", newToken);
                response.addHeader(HttpHeaders.SET_COOKIE, AuthCookie.build(newToken, cookieSecure).toString());

                HttpServletRequest requestWrapper = withAuthorizationHeader(request, "Bearer " + newToken);

                UsernamePasswordAuthenticationToken authenticationToken = getAuthenticationToken(newToken);

                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                chain.doFilter(requestWrapper, response);
                return;
            } else {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
        } catch (JWTVerificationException e) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        }
    }

    private UsernamePasswordAuthenticationToken getAuthenticationToken(String token) {

        String subject = JWT.require(jwtConfig.algoritmo()).build().verify(token).getSubject();

        if (subject == null) {
            return null;
        }

        Users usuario = usersRepository.findById(Long.parseLong(subject)).orElse(null);
        if (usuario == null || usuario.getStatus() == StatusUsuario.INATIVO) {
            return null;
        }

        Collection<GrantedAuthority> authorities = permissaoService.autorizacoesDe(usuario.getUserRole()).stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());

        return new UsernamePasswordAuthenticationToken(usuario, null, authorities);
    }
}
