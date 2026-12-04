package com.vins.patrium.controller;

import com.vins.patrium.dto.MotivoDTO;
import com.vins.patrium.dto.ResetPasswordDTO;
import com.vins.patrium.dto.UserLoginDTO;
import com.vins.patrium.dto.UserRegisterDTO;
import com.vins.patrium.dto.resposta.UserRespostaDTO;
import com.vins.patrium.entity.Users;
import com.vins.patrium.security.AuthCookie;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.security.BlacklistToken;
import com.vins.patrium.security.PermissaoService;
import com.vins.patrium.service.UsersService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UsersController {

    private final UsersService userService;
    private final BlacklistToken tokenBlacklist;
    private final PermissaoService permissaoService;
    private final boolean cookieSecure;

    public UsersController(UsersService userService, BlacklistToken tokenBlacklist, PermissaoService permissaoService,
            @Value("${app.cookie.secure:false}") boolean cookieSecure) {
        this.userService = userService;
        this.tokenBlacklist = tokenBlacklist;
        this.permissaoService = permissaoService;
        this.cookieSecure = cookieSecure;
    }

    /**
     * O token nunca volta no corpo da resposta (não deve ser acessível a JavaScript no
     * navegador): vai só no cookie httpOnly (ver AuthCookie). O corpo traz os dados do
     * usuário logado, equivalentes ao que /users/me devolveria.
     */
    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@RequestBody UserLoginDTO userLogin) {
        try {
            String token = userService.loginUser(userLogin);
            Users user = userService.getUserFromToken("Bearer " + token);
            List<String> modulos = permissaoService.modulosDe(user.getUserRole()).stream().map(Enum::name).toList();
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, AuthCookie.build(token, cookieSecure).toString())
                    .body(UserRespostaDTO.de(user, modulos));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Email ou senha inválidos");
        }
    }

    @PostMapping("/register")
    @PreAuthorize("hasAuthority('" + Autorizacoes.USUARIO_MANAGE + "')")
    public ResponseEntity<?> registerUser(@RequestBody UserRegisterDTO register, @RequestHeader("Authorization") String token) {
        try {
            Users ator = userService.getUserFromToken(token);
            userService.registerUser(register, ator);
            return ResponseEntity.ok(null);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Cadastro não concluído: " + e.getMessage());
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@RequestHeader("Authorization") String token) {
        try {
            Users user = userService.getUserFromToken(token);
            if (user == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
            List<String> modulos = permissaoService.modulosDe(user.getUserRole()).stream().map(Enum::name).toList();
            return ResponseEntity.ok(UserRespostaDTO.de(user, modulos));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    /** "Meu perfil": nome, sobrenome, e-mail e telefone do próprio usuário. */
    @PatchMapping("/me")
    public ResponseEntity<?> atualizarPerfil(@RequestBody Map<String, String> body, @RequestHeader("Authorization") String token) {
        try {
            Users user = userService.getUserFromToken(token);
            Users salvo = userService.atualizarPerfil(user, body.get("name"), body.get("lastName"), body.get("email"), body.get("telefone"));
            List<String> modulos = permissaoService.modulosDe(salvo.getUserRole()).stream().map(Enum::name).toList();
            return ResponseEntity.ok(UserRespostaDTO.de(salvo, modulos));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PatchMapping("/me/senha")
    public ResponseEntity<?> trocarSenha(@RequestBody Map<String, String> body, @RequestHeader("Authorization") String token) {
        try {
            userService.trocarSenha(userService.getUserFromToken(token), body.get("senhaAtual"), body.get("novaSenha"));
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /** Preferências da interface (JSON livre). Sem preferências salvas: 204. */
    @GetMapping(value = "/me/preferencias", produces = "application/json")
    public ResponseEntity<?> preferencias(@RequestHeader("Authorization") String token) {
        String json = userService.preferencias(userService.getUserFromToken(token));
        return json == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(json);
    }

    @PutMapping(value = "/me/preferencias", consumes = "application/json")
    public ResponseEntity<?> salvarPreferencias(@RequestBody String json, @RequestHeader("Authorization") String token) {
        try {
            userService.salvarPreferencias(userService.getUserFromToken(token), json);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/user")
    @PreAuthorize("hasAuthority('" + Autorizacoes.USUARIO_MANAGE + "')")
    public ResponseEntity<?> getUser(@RequestParam("registration") String registration, @RequestHeader("Authorization") String token) {
        try {
            userService.getUserFromToken(token);
            String name = userService.searchUser(registration);
            return ResponseEntity.ok(Map.of("name", name));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    @GetMapping("/search")
    @PreAuthorize("hasAuthority('" + Autorizacoes.USUARIO_MANAGE + "')")
    public ResponseEntity<?> searchUsers(@RequestHeader("Authorization") String token) {
        try {
            userService.getUserFromToken(token);
            List<UserRespostaDTO> users = userService.searchUsers().stream().map(UserRespostaDTO::de).toList();
            return ResponseEntity.ok(users);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    @GetMapping("/responsaveis")
    public ResponseEntity<?> responsaveis(@RequestHeader("Authorization") String token) {
        try {
            userService.getUserFromToken(token);
            List<UserRespostaDTO> users = userService.listarResponsaveis().stream().map(UserRespostaDTO::de).toList();
            return ResponseEntity.ok(users);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    @PatchMapping("/{id}/unidade")
    @PreAuthorize("hasAuthority('" + Autorizacoes.USUARIO_MANAGE + "')")
    public ResponseEntity<?> definirUnidade(@RequestHeader("Authorization") String token, @PathVariable long id,
            @RequestBody Map<String, Long> body) {
        try {
            Users ator = userService.getUserFromToken(token);
            return ResponseEntity.ok(UserRespostaDTO.de(userService.definirUnidade(id, body.get("unidadeId"), ator)));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PatchMapping("/{id}/reativar")
    @PreAuthorize("hasAuthority('" + Autorizacoes.USUARIO_MANAGE + "')")
    public ResponseEntity<?> reativarUsuario(@RequestHeader("Authorization") String token, @PathVariable long id,
            @RequestBody(required = false) MotivoDTO motivo) {
        try {
            Users ator = userService.getUserFromToken(token);
            String texto = motivo != null ? motivo.getTexto() : null;
            Users reativado = userService.reativarUsuario(id, ator, texto);
            return ResponseEntity.ok(UserRespostaDTO.de(reativado));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Falha ao reativar usuário: " + e.getMessage());
        }
    }

    @PatchMapping("/{id}/inativar")
    @PreAuthorize("hasAuthority('" + Autorizacoes.USUARIO_MANAGE + "')")
    public ResponseEntity<?> inativarUsuario(@RequestHeader("Authorization") String token, @PathVariable long id,
            @RequestBody MotivoDTO motivo) {
        try {
            Users user = userService.getUserFromToken(token);
            HttpStatus status = userService.inativarUsuario(id, user, motivo.getTexto());

            if (status == HttpStatus.OK) {
                return ResponseEntity.status(status).body("Usuário inativado com sucesso");
            } else if(status == HttpStatus.NOT_FOUND) {
                return ResponseEntity.status(status).body("Usuário não encontrado");
            }else {
                return ResponseEntity.badRequest().build();
            }

        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @PatchMapping("/reset-password")
    @PreAuthorize("hasAuthority('" + Autorizacoes.USUARIO_MANAGE + "')")
    public ResponseEntity<?> resetPassword(@RequestBody ResetPasswordDTO reset, @RequestHeader("Authorization") String token){
        try {
            Users ator = userService.getUserFromToken(token);
            HttpStatus status = userService.resetPassword(reset, ator);
            if (status == HttpStatus.OK) {
                return ResponseEntity.status(status).body("Senha alterada com sucesso");
            } else if(status == HttpStatus.NOT_FOUND) {
                return ResponseEntity.status(status).body("Usuário não encontrado");
            }else {
                return ResponseEntity.badRequest().build();
            }
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @DeleteMapping("/logout")
    public ResponseEntity<String> logoutUser(@RequestHeader("Authorization") String token,
            @CookieValue(name = AuthCookie.NOME, required = false) String tokenCookie) {
        try {
            tokenBlacklist.invalidateToken(token);
            // Se o TokenFilter renovou o token nesta mesma requisição, o header traz o novo;
            // o do cookie (o que o navegador tinha) também precisa deixar de valer.
            if (tokenCookie != null && !tokenCookie.isBlank()) {
                tokenBlacklist.invalidateToken(tokenCookie);
            }
            ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, AuthCookie.clear(cookieSecure).toString());
            if (tokenBlacklist.isTokenInvalidated(token)) {
                return response.body("Logout realizado com sucesso");
            } else {
                return ResponseEntity.badRequest().body("O token não pôde ser invalidado.");
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
