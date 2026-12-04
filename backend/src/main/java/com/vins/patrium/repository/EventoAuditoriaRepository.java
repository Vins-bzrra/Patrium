package com.vins.patrium.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.vins.patrium.entity.EventoAuditoria;

@Repository
public interface EventoAuditoriaRepository extends JpaRepository<EventoAuditoria, Long>, JpaSpecificationExecutor<EventoAuditoria> {

	List<EventoAuditoria> findByTipoEntidadeAndEntidadeIdOrderByDataHoraDesc(String tipoEntidade, Long entidadeId);

	List<EventoAuditoria> findByOrderByDataHoraDesc(Pageable pageable);

	@org.springframework.data.jpa.repository.Query("select distinct e.atorNome from EventoAuditoria e order by e.atorNome")
	List<String> atoresDistintos();

	List<EventoAuditoria> findByDataHoraBetweenOrderByDataHoraDesc(LocalDateTime inicio, LocalDateTime fim);

	List<EventoAuditoria> findByAtorIdAndDataHoraBetweenOrderByDataHoraDesc(Long atorId, LocalDateTime inicio, LocalDateTime fim);
}
