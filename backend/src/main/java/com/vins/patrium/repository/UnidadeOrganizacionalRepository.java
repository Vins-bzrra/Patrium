package com.vins.patrium.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.vins.patrium.entity.UnidadeOrganizacional;

@Repository
public interface UnidadeOrganizacionalRepository extends JpaRepository<UnidadeOrganizacional, Long> {

	List<UnidadeOrganizacional> findByAtivaTrue();

	List<UnidadeOrganizacional> findByUnidadePaiIdAndAtivaTrue(Long unidadePaiId);

	List<UnidadeOrganizacional> findByUnidadePaiIsNullAndAtivaTrue();

	boolean existsByUnidadePaiIdAndAtivaTrue(Long unidadePaiId);

	@Query("select u.nome from UnidadeOrganizacional u order by u.nome")
	List<String> nomes();

}
