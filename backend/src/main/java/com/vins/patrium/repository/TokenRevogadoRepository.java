package com.vins.patrium.repository;

import com.vins.patrium.entity.TokenRevogado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface TokenRevogadoRepository extends JpaRepository<TokenRevogado, String> {

	@Modifying
	@Query("DELETE FROM TokenRevogado t WHERE t.expiraEm < :agora")
	int deleteExpirados(LocalDateTime agora);
}
