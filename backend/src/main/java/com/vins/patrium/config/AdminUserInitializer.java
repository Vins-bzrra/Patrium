package com.vins.patrium.config;

import com.vins.patrium.entity.StatusUsuario;
import com.vins.patrium.entity.UserRole;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.UsersRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class AdminUserInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminUserInitializer.class);

    /** Sem caracteres ambíguos (0/O, 1/l/I) para a senha poder ser digitada a partir do log. */
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final int TAMANHO_SENHA = 12;

    private final UsersRepository usersRepository;
    private final PasswordEncoder passwordEncoder;

    private final String adminRegistrationNumber;
    private final String adminPassword;

    public AdminUserInitializer(
            UsersRepository usersRepository,
            PasswordEncoder passwordEncoder,
            @Value("${patrium.admin.registration-number}") String adminRegistrationNumber,
            @Value("${patrium.admin.password}") String adminPassword
    ) {
        this.usersRepository = usersRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminRegistrationNumber = adminRegistrationNumber;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (usersRepository.findByRegistrationNumber(adminRegistrationNumber).isPresent()) {
            return;
        }

        // Sem ADMIN_PASSWORD, cada banco novo ganha uma senha aleatória, exibida uma única vez no log.
        boolean senhaGerada = adminPassword == null || adminPassword.isBlank();
        String senha = senhaGerada ? gerarSenha() : adminPassword;

        Users admin = new Users();
        admin.setName("Admin");
        admin.setLastName("Admin");
        admin.setRegistrationNumber(adminRegistrationNumber);
        admin.setPassword(passwordEncoder.encode(senha));
        admin.setUserRole(UserRole.ADMIN);
        admin.setStatus(StatusUsuario.ATIVO);

        usersRepository.save(admin);

        if (senhaGerada) {
            log.warn("""

                    ================================================================
                      Patrium: administrador criado
                        Matrícula: {}
                        Senha:     {}
                      Guarde esta senha: ela não será exibida novamente.
                    ================================================================
                    """, adminRegistrationNumber, senha);
        }
    }

    private static String gerarSenha() {
        SecureRandom random = new SecureRandom();
        StringBuilder senha = new StringBuilder(TAMANHO_SENHA);
        for (int i = 0; i < TAMANHO_SENHA; i++) {
            senha.append(ALFABETO.charAt(random.nextInt(ALFABETO.length())));
        }
        return senha.toString();
    }
}
