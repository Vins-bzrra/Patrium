package com.vins.patrium.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.vins.patrium.entity.Localizacao;

@Repository
public interface LocalizacaoRepository extends JpaRepository<Localizacao, Long> {

	List<Localizacao> findByAtivaTrue();

	List<Localizacao> findByUnidadeOrganizacionalIdAndAtivaTrue(Long unidadeOrganizacionalId);
}
