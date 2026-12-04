package com.vins.patrium.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vins.patrium.entity.CategoriaChamado;
import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.PrioridadeChamado;
import com.vins.patrium.entity.StatusChamado;

@Repository
public interface ChamadoRepository extends JpaRepository<Chamado, Long>, JpaSpecificationExecutor<Chamado> {

	long countBySolicitanteId(Long solicitanteId);

	List<Chamado> findBySolicitanteIdAndStatusNotIn(Long solicitanteId, List<StatusChamado> statusExcluidos);

	List<Chamado> findByStatusNotIn(List<StatusChamado> statusExcluidos);

	List<Chamado> findByStatusIn(List<StatusChamado> status);

	List<Chamado> findBySolicitanteId(Long solicitanteId);

	long countByStatusNotIn(List<StatusChamado> status);

	List<Chamado> findByUnidadeIdInOrderByIdDesc(java.util.Collection<Long> unidadeIds);

	List<Chamado> findByItemIdOrderByIdDesc(Long itemId);

	@Query("select c.unidade.id from Chamado c where c.unidade is not null")
	List<Long> unidadeDeCadaChamado();

	long countByStatus(StatusChamado status);

	long countByPrioridadeInAndStatusNotIn(List<PrioridadeChamado> prioridades, List<StatusChamado> status);

	List<Chamado> findByResponsavelIsNullAndStatusInAndPrioridadeIn(List<StatusChamado> status, List<PrioridadeChamado> prioridades);

	List<Chamado> findByResponsavelIdAndStatusIn(Long responsavelId, List<StatusChamado> status);

	@Query("select c from Chamado c where (cast(c.id as string) = :termo or lower(c.titulo) like :like or lower(c.descricao) like :like) "
			+ "and (:solicitanteId is null or c.solicitante.id = :solicitanteId) order by c.dataAbertura desc")
	List<Chamado> buscar(@Param("termo") String termo, @Param("like") String like, @Param("solicitanteId") Long solicitanteId,
			Pageable pageable);

	/** Para relatórios: uma única consulta (join fetch) em vez de uma consulta extra por chamado e por
	 * associação (essas são @ManyToOne EAGER: unidade, solicitante, responsável, item e as do item). */
	@Query("select distinct c from Chamado c left join fetch c.unidade left join fetch c.solicitante left join fetch c.responsavel "
			+ "left join fetch c.item it left join fetch it.unidadeResponsavel left join fetch it.localizacao left join fetch it.categoria")
	List<Chamado> findAllParaRelatorio();

	// Opções de filtro dos relatórios: só os valores distintos, sem carregar os chamados.

	@Query("select distinct c.categoria from Chamado c")
	List<CategoriaChamado> categoriasDistintas();

	@Query("select distinct c.status from Chamado c")
	List<StatusChamado> statusDistintos();

	@Query("select distinct trim(concat(r.name, ' ', coalesce(r.lastName, ''))) from Chamado c join c.responsavel r")
	List<String> responsaveisDistintos();

}
