package com.vins.patrium.security;

import com.vins.patrium.repository.UsersRepository;
import com.vins.patrium.security.filter.TokenFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final BlacklistToken blacklistToken;
    private final UsersRepository usersRepository;
    private final PermissaoService permissaoService;
    private final boolean cookieSecure;
    private final JwtConfig jwtConfig;
    private final List<String> allowedOrigins;

    public SecurityConfig(BlacklistToken blacklistToken, UsersRepository usersRepository, PermissaoService permissaoService,
            @Value("${app.cookie.secure:false}") boolean cookieSecure, JwtConfig jwtConfig,
            @Value("${patrium.cors.allowed-origins:}") List<String> allowedOrigins) {
        this.blacklistToken = blacklistToken;
        this.usersRepository = usersRepository;
        this.permissaoService = permissaoService;
        this.cookieSecure = cookieSecure;
        this.jwtConfig = jwtConfig;
        this.allowedOrigins = allowedOrigins.stream().map(String::trim).filter(o -> !o.isEmpty()).toList();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/api/users/login").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Única área aberta a usuários externos (USER); a posse do chamado é checada no service.
                        .requestMatchers(HttpMethod.GET, "/api/users/me").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/users/logout").authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/api/users/me", "/api/users/me/senha").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/users/me/preferencias").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/users/me/preferencias").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/chamado", "/api/chamado/*", "/api/chamado/*/comentarios").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/chamado", "/api/chamado/*/comentarios").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/chamado/*/favorito").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/chamado/*/favorito").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/notificacoes", "/api/busca").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/transferencia/*/documento").authenticated()
                        // Assinar: a posse (chamado do cliente externo, ou reautenticação para a equipe interna) é checada no service.
                        .requestMatchers(HttpMethod.POST, "/api/transferencia/*/documento/assinar").authenticated()
                        .anyRequest().hasAuthority(Autorizacoes.ACESSO_INTERNO)
                )
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                // Sem autenticação válida: 401 (o frontend volta ao login). Autenticado sem permissão: 403.
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler((request, response, e) -> {
                            response.setStatus(HttpStatus.FORBIDDEN.value());
                            response.setContentType("text/plain;charset=UTF-8");
                            response.getWriter().write("Você não tem permissão para esta ação.");
                        }))
                .addFilterBefore(new TokenFilter(blacklistToken, usersRepository, permissaoService, cookieSecure, jwtConfig), UsernamePasswordAuthenticationFilter.class)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }

    /**
     * No Docker o frontend (nginx) e a API respondem na mesma origem, então nenhum CORS é necessário.
     * Só quem servir o frontend em outro endereço precisa liberar a origem em CORS_ALLOWED_ORIGINS
     * (lista separada por vírgula, aceita curingas como http://192.168.*.*:*).
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
