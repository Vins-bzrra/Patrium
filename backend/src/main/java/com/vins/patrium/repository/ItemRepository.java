package com.vins.patrium.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.vins.patrium.entity.Item;
import com.vins.patrium.entity.StatusItem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;


@Repository
public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item>{

	Optional<Item> findByPatrimonio(String patrimonio);

	Optional<Item> findByNumeroSerie(String numeroSerie);

	boolean existsByPatrimonioAndIdNot(String patrimonio, Long id);

	List<Item> findByUnidadeResponsavelIdAndLocalizacaoIdAndStatusNot(Long unidadeResponsavelId, Long localizacaoId, StatusItem status);

	List<Item> findByUnidadeResponsavelIdAndStatusNot(Long unidadeResponsavelId, StatusItem status);

	boolean existsByUnidadeResponsavelIdAndStatusNot(Long unidadeResponsavelId, StatusItem status);

	boolean existsByLocalizacaoIdAndStatusNot(Long localizacaoId, StatusItem status);

	List<Item> findByStatusNot(StatusItem status);

	List<Item> findByStatus(StatusItem status);

	long countByStatus(StatusItem status);

	@Query("select distinct i.marca from Item i order by i.marca")
	List<String> marcasDistintas();

	@Query("select distinct c.nome from Item i join i.categoria c order by c.nome")
	List<String> categoriasDistintas();

	@Query("select distinct u.nome from Item i join i.unidadeResponsavel u order by u.nome")
	List<String> unidadesDistintas();

	@Query("select distinct l.nome from Item i join i.localizacao l order by l.nome")
	List<String> localizacoesDistintas();

	@Query("select distinct i.status from Item i")
	List<StatusItem> statusDistintos();

	long countByLocalizacaoIsNull();

	List<Item> findByUnidadeResponsavelIdInOrderById(java.util.Collection<Long> unidadeIds);

	List<Item> findByLocalizacaoIdOrderById(Long localizacaoId);

	List<Item> findByCategoriaIdInOrderById(java.util.Collection<Long> categoriaIds);

	/** [unidadeId, categoriaId] de cada item, para contagens sem carregar entidades. */
	@Query("select i.unidadeResponsavel.id, i.categoria.id from Item i")
	List<Object[]> unidadeECategoriaDeCadaItem();

	List<Item> findByNumeroSerieIsNullAndStatusNot(StatusItem status);

	List<Item> findByResponsavelAtualIsNotNullAndEmprestimoDevolucaoPrevistaBefore(LocalDate data);

	@Query("select i from Item i where lower(i.patrimonio) like :like or lower(coalesce(i.numeroSerie, '')) like :like "
			+ "or lower(i.marca) like :like or lower(i.modelo) like :like or lower(coalesce(i.descricao, '')) like :like "
			+ "order by i.patrimonio")
	List<Item> buscar(@Param("like") String like, Pageable pageable);

	/** Para relatórios: traz unidade/localização/categoria numa única consulta (join fetch), em vez de
	 * uma consulta extra por item e por associação (essas são @ManyToOne EAGER) a cada findAll(). */
	@Query("select distinct i from Item i left join fetch i.unidadeResponsavel left join fetch i.localizacao left join fetch i.categoria")
	List<Item> findAllParaRelatorio();

	/** [patrimonio, descricao, marca, modelo] de cada item, para rotular o histórico de alterações. */
	@Query("select i.patrimonio, i.descricao, i.marca, i.modelo from Item i")
	List<Object[]> rotulosDeItens();

}
