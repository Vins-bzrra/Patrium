package com.vins.patrium.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vins.patrium.entity.StatusTransferencia;
import com.vins.patrium.entity.TipoTransferencia;
import com.vins.patrium.entity.Transferencia;

@Repository
public interface TransferenciaRepository extends JpaRepository<Transferencia, Long> {

	List<Transferencia> findByDataSolicitacaoBetween(LocalDateTime inicio, LocalDateTime fim);

	Page<Transferencia> findByTipo(TipoTransferencia tipo, Pageable pageable);

	List<Transferencia> findByChamadoIdInOrderByIdAsc(Collection<Long> chamadoIds);

	List<Transferencia> findByStatusIn(Collection<StatusTransferencia> status);

	long countByStatus(StatusTransferencia status);

	@Query("select distinct t from Transferencia t left join t.itens it "
			+ "where t.unidadeDestino.id in :unidades or it.unidadeOrigem.id in :unidades order by t.id desc")
	List<Transferencia> envolvendoUnidades(@Param("unidades") Collection<Long> unidades);

	@Query("select distinct t from Transferencia t join t.itens it where it.item.id in :itens order by t.id desc")
	List<Transferencia> envolvendoItens(@Param("itens") Collection<Long> itens);

	/** [transferenciaId, unidadeDestinoId, unidadeOrigemId] por item transferido (para contagens). */
	@Query("select t.id, t.unidadeDestino.id, it.unidadeOrigem.id from Transferencia t left join t.itens it")
	List<Object[]> unidadesEnvolvidas();

	@Query("select distinct t from Transferencia t left join t.itens it left join it.item i "
			+ "where cast(t.id as string) = :termo or lower(coalesce(t.motivo, '')) like :like or lower(i.patrimonio) like :like "
			+ "order by t.id desc")
	List<Transferencia> buscar(@Param("termo") String termo, @Param("like") String like, Pageable pageable);

	/** Para relatórios: uma única consulta (join fetch) em vez de uma consulta extra por transferência,
	 * por item transferido e por associação (todas @ManyToOne EAGER). */
	@Query("select distinct t from Transferencia t left join fetch t.unidadeDestino left join fetch t.localizacaoDestino "
			+ "left join fetch t.solicitante left join fetch t.itens it left join fetch it.item i "
			+ "left join fetch it.unidadeOrigem left join fetch it.localizacaoOrigem "
			+ "left join fetch i.unidadeResponsavel left join fetch i.localizacao left join fetch i.categoria")
	List<Transferencia> findAllParaRelatorio();

	@Query("select distinct t.status from Transferencia t")
	List<StatusTransferencia> statusDistintos();

}
