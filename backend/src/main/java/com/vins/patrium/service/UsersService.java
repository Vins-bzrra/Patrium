package com.vins.patrium.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.vins.patrium.dto.ResetPasswordDTO;
import com.vins.patrium.dto.UserLoginDTO;
import com.vins.patrium.dto.UserRegisterDTO;
import com.vins.patrium.entity.AcaoAuditoria;
import com.vins.patrium.entity.HistoricoInativacaoUsuario;
import com.vins.patrium.entity.StatusUsuario;
import com.vins.patrium.entity.UserRole;
import com.vins.patrium.entity.UnidadeOrganizacional;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.UnidadeOrganizacionalRepository;
import com.vins.patrium.repository.HistoricoInativacaoUsuarioRepository;
import com.vins.patrium.repository.UsersRepository;
import com.vins.patrium.security.JwtConfig;
import com.vins.patrium.security.filter.TokenFilter;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Service
@AllArgsConstructor
public class UsersService {
    private UsersRepository usersRepository;
    private HistoricoInativacaoUsuarioRepository historyRepository;
    private PasswordEncoder passwordEncoder;
    private AuditoriaService auditoriaService;
    private UnidadeOrganizacionalRepository unidadeRepository;
    private JwtConfig jwtConfig;

    public String loginUser(UserLoginDTO login) throws Exception {
        Users user = usersRepository.findByRegistrationNumber(login.getRegistrationNumber()).orElseThrow(() -> new Exception("Usuário não encontrado"));
        if (user.getStatus() == StatusUsuario.INATIVO) {
            throw new Exception("Usuário inativo");
        }
        if (!passwordEncoder.matches(login.getPassword(), user.getPassword())) {
            throw new Exception("Senha inválida");
        }

        String token = JWT.create().withSubject(user.getId().toString())
                .withExpiresAt(new Date(System.currentTimeMillis() + JwtConfig.TOKEN_EXPIRACAO))
                .sign(jwtConfig.algoritmo());

        return token;
    }

    public void registerUser(UserRegisterDTO register, Users ator) {
        UserRole papel;
        try {
            papel = UserRole.valueOf(register.getUserRole());
        } catch (Exception e) {
            throw new RuntimeException("Papel inválido.");
        }
        UnidadeOrganizacional unidade = register.getUnidadeId() != null
                ? unidadeRepository.findById(register.getUnidadeId()).orElseThrow(() -> new RuntimeException("Unidade não encontrada."))
                : null;
        if (papel == UserRole.USER && unidade == null) {
            throw new RuntimeException("Informe a unidade do usuário externo.");
        }
        validarNovaSenha(register.getPassword());
        try {
            String name = register.getName();
            String lastName = register.getLastName();
            String registartionNumber = register.getRegistrationNumber();
            String password = register.getPassword();
            UserRole role = UserRole.valueOf(register.getUserRole());

            String encodedPassword = passwordEncoder.encode(password);
            Users user = new Users();
            user.setName(name);
            user.setLastName(lastName);
            user.setRegistrationNumber(registartionNumber);
            user.setPassword(encodedPassword);
            user.setUserRole(role);
            user.setStatus(StatusUsuario.ATIVO);
            user.setUnidade(unidade);
            user.setEmail(normalizarEmail(register.getEmail(), null));
            user.setTelefone(normalizarTelefone(register.getTelefone()));

            Users salvo = usersRepository.save(user);

            auditoriaService.registrar("Users", salvo.getId(), AcaoAuditoria.CRIACAO, ator, null,
                    role.name(), "Usuário cadastrado: " + registartionNumber);

        } catch (IllegalArgumentException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Falha ao registrar o usuário", e);
        }
    }

    /** Dados que o próprio usuário pode alterar no "Meu perfil". */
    @Transactional
    public Users atualizarPerfil(Users user, String nome, String sobrenome, String email, String telefone) {
        if (nome == null || nome.isBlank()) {
            throw new RuntimeException("Informe o nome.");
        }
        Users atual = usersRepository.findById(user.getId()).orElseThrow(() -> new RuntimeException("Usuário não encontrado."));
        String antes = descreverPerfil(atual);
        atual.setName(nome.trim());
        atual.setLastName(sobrenome == null ? "" : sobrenome.trim());
        try {
            atual.setEmail(normalizarEmail(email, atual.getId()));
            atual.setTelefone(normalizarTelefone(telefone));
        } catch (IllegalArgumentException e) {
            throw new RuntimeException(e.getMessage());
        }
        Users salvo = usersRepository.save(atual);
        auditoriaService.registrar("Users", salvo.getId(), AcaoAuditoria.ATUALIZACAO, salvo, antes,
                descreverPerfil(salvo), "Perfil atualizado pelo próprio usuário");
        return salvo;
    }

    /** Troca de senha pelo próprio usuário (exige a senha atual). */
    @Transactional
    public void trocarSenha(Users user, String senhaAtual, String novaSenha) {
        Users atual = usersRepository.findById(user.getId()).orElseThrow(() -> new RuntimeException("Usuário não encontrado."));
        if (senhaAtual == null || !passwordEncoder.matches(senhaAtual, atual.getPassword())) {
            throw new RuntimeException("A senha atual não confere.");
        }
        validarNovaSenha(novaSenha);
        if (passwordEncoder.matches(novaSenha, atual.getPassword())) {
            throw new RuntimeException("A nova senha deve ser diferente da atual.");
        }
        atual.setPassword(passwordEncoder.encode(novaSenha));
        usersRepository.save(atual);
        auditoriaService.registrar("Users", atual.getId(), AcaoAuditoria.ATUALIZACAO, atual, null, null,
                "Senha alterada pelo próprio usuário");
    }

    public String preferencias(Users user) {
        return usersRepository.findById(user.getId()).map(Users::getPreferencias).orElse(null);
    }

    @Transactional
    public void salvarPreferencias(Users user, String json) {
        if (json != null && json.length() > 10_000) {
            throw new RuntimeException("Preferências muito grandes.");
        }
        Users atual = usersRepository.findById(user.getId()).orElseThrow(() -> new RuntimeException("Usuário não encontrado."));
        atual.setPreferencias(json);
        usersRepository.save(atual);
    }

    private String descreverPerfil(Users u) {
        return u.getName() + " " + u.getLastName() + " | " + (u.getEmail() == null ? "-" : u.getEmail()) + " | "
                + (u.getTelefone() == null ? "-" : u.getTelefone());
    }

    private String normalizarEmail(String email, Long idAtual) {
        if (email == null || email.isBlank()) return null;
        String e = email.trim().toLowerCase();
        if (!e.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("E-mail inválido.");
        }
        usersRepository.findByEmailIgnoreCase(e).ifPresent(outro -> {
            if (!outro.getId().equals(idAtual)) throw new IllegalArgumentException("Este e-mail já está em uso por outro usuário.");
        });
        return e;
    }

    /** Política mínima: 8+ caracteres com letras e números. */
    private static void validarNovaSenha(String senha) {
        if (senha == null || senha.length() < 8 || !senha.matches(".*[A-Za-z].*") || !senha.matches(".*\\d.*")) {
            throw new RuntimeException("A senha deve ter pelo menos 8 caracteres, com letras e números.");
        }
    }

    private String normalizarTelefone(String telefone) {
        if (telefone == null || telefone.isBlank()) return null;
        String digitos = telefone.replaceAll("\\D", "");
        if (digitos.length() < 10 || digitos.length() > 13) {
            throw new IllegalArgumentException("Telefone inválido. Informe DDD e número.");
        }
        return telefone.trim();
    }

    /** Define (ou remove, para não USER) a unidade de um usuário. */
    @Transactional
    public Users definirUnidade(long id, Long unidadeId, Users ator) {
        Users user = usersRepository.findById(id).orElseThrow(() -> new RuntimeException("Usuário não encontrado."));
        UnidadeOrganizacional unidade = unidadeId != null
                ? unidadeRepository.findById(unidadeId).orElseThrow(() -> new RuntimeException("Unidade não encontrada."))
                : null;
        if (unidade == null && user.getUserRole() == UserRole.USER) {
            throw new RuntimeException("O usuário externo precisa ter uma unidade.");
        }
        String anterior = user.getUnidade() != null ? user.getUnidade().getNome() : null;
        user.setUnidade(unidade);
        Users salvo = usersRepository.save(user);
        auditoriaService.registrar("Users", salvo.getId(), AcaoAuditoria.ATUALIZACAO, ator, anterior,
                unidade != null ? unidade.getNome() : null, "Unidade do usuário " + salvo.getRegistrationNumber() + " alterada");
        return salvo;
    }

    /** Ativos e inativos: a tela de Administração precisa dos inativos para poder reativá-los. */
    public List<Users> searchUsers() {
        return usersRepository.findAll(Sort.by("name", "lastName"));
    }

    /** Usuários que podem ser atribuídos como responsáveis por um chamado. */
    public List<Users> listarResponsaveis() {
        return usersRepository.findByStatusAndUserRoleIn(StatusUsuario.ATIVO, List.of(UserRole.OPERATOR, UserRole.ADMIN));
    }

    @Transactional
    public Users reativarUsuario(long id, Users responsavel, String motivo) {
        Users user = usersRepository.findById(id).orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        if (user.getStatus() == StatusUsuario.ATIVO) {
            throw new RuntimeException("Usuário já está ativo");
        }

        user.setStatus(StatusUsuario.ATIVO);
        Users salvo = usersRepository.save(user);

        auditoriaService.registrar("Users", salvo.getId(), AcaoAuditoria.ATUALIZACAO, responsavel,
                "INATIVO", "ATIVO", "Usuário reativado: " + salvo.getRegistrationNumber()
                        + (motivo != null && !motivo.isBlank() ? " (motivo: " + motivo + ")" : ""));

        return salvo;
    }

    /**
     * Baixa lógica: o usuário nunca é excluído fisicamente, apenas marcado como INATIVO.
     * Um usuário inativo não consegue mais autenticar (ver loginUser), mas seu registro
     * histórico permanece íntegro para auditoria (quem criou/alterou registros no passado).
     */
    @Transactional
    public HttpStatus inativarUsuario(long id, Users responsavel, String motivo) {
        try {
            Users user = usersRepository.findById(id).orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

            if (user.getStatus() == StatusUsuario.INATIVO) {
                throw new RuntimeException("Usuário já está inativo");
            }

            HistoricoInativacaoUsuario historico = new HistoricoInativacaoUsuario();
            historico.setNomeUsuarioInativado(user.getName());
            historico.setSobrenomeUsuarioInativado(user.getLastName());
            historico.setMatriculaUsuarioInativado(user.getRegistrationNumber());
            historico.setMatriculaResponsavel(responsavel.getRegistrationNumber());
            historico.setMotivo(motivo);
            historico.setDataHora(LocalDateTime.now());
            historyRepository.save(historico);

            user.setStatus(StatusUsuario.INATIVO);
            usersRepository.save(user);

            auditoriaService.registrar("Users", user.getId(), AcaoAuditoria.INATIVACAO, responsavel,
                    "ATIVO", "INATIVO", "Usuário inativado: " + user.getRegistrationNumber() + " (motivo: " + motivo + ")");

            return HttpStatus.OK;
        } catch (RuntimeException e) {
            return HttpStatus.NOT_FOUND;
        } catch (Exception e) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }

    public HttpStatus resetPassword(ResetPasswordDTO reset, Users ator) {
        validarNovaSenha(reset.getNewPassword());
        try {
            Users user = usersRepository.findById(Long.parseLong(reset.getIdUser())).orElseThrow(() -> new RuntimeException("Usuário não encontrado"));
            String encondedPassword = passwordEncoder.encode(reset.getNewPassword());
            user.setPassword(encondedPassword);
            usersRepository.save(user);

            auditoriaService.registrar("Users", user.getId(), AcaoAuditoria.ATUALIZACAO, ator, null, null,
                    "Senha redefinida para o usuário: " + user.getRegistrationNumber());

            return HttpStatus.OK;
        } catch (RuntimeException e) {
            return HttpStatus.NOT_FOUND;
        }catch (Exception e) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }

    }

    public String searchUser(String registrationNumber) {
        try {
            Users user = usersRepository.findByRegistrationNumber(registrationNumber).orElseThrow(() -> new RuntimeException("Usuário não encontrado"));
            return user.getName() + " " + user.getLastName();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public Users getUserFromToken(String token) throws JWTVerificationException {
        try {
            token = token.replace(TokenFilter.ATRIBUTO_PREFIXO, "");
            JWTVerifier verifier = JWT.require(jwtConfig.algoritmo()).build();
            DecodedJWT jwt = verifier.verify(token);
            Long userId = Long.parseLong(jwt.getSubject());
            Users user = usersRepository.findById(userId).orElse(null);
            return user;
        } catch (JWTVerificationException e) {
            throw new IllegalArgumentException("Token inválido");
        }
    }
}
