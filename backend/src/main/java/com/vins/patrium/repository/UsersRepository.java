package com.vins.patrium.repository;

import com.vins.patrium.entity.StatusUsuario;
import com.vins.patrium.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsersRepository extends JpaRepository<Users, Long> {

    Optional<Users> findByRegistrationNumber(String registrationNumber);
    Optional<Users> findByEmailIgnoreCase(String email);

    List<Users> findByStatus(StatusUsuario status);

    List<Users> findByStatusAndUserRoleIn(StatusUsuario status, List<com.vins.patrium.entity.UserRole> roles);
}
