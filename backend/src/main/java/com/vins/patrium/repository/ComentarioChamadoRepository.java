package com.vins.patrium.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.vins.patrium.entity.ComentarioChamado;

@Repository
public interface ComentarioChamadoRepository extends JpaRepository<ComentarioChamado, Long> {

	List<ComentarioChamado> findByChamadoIdOrderByDataHoraAsc(Long chamadoId);

	/** Atualizações feitas por outras pessoas nos chamados abertos por um usuário. */
	@Query("select c from ComentarioChamado c where c.chamado.solicitante.id = :usuarioId and c.autor.id <> :usuarioId "
			+ "and c.dataHora > :desde order by c.dataHora desc")
	List<ComentarioChamado> atualizacoesDeTerceiros(@Param("usuarioId") Long usuarioId, @Param("desde") LocalDateTime desde);
}
