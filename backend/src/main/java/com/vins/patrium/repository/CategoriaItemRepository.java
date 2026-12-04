package com.vins.patrium.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.vins.patrium.entity.CategoriaItem;

@Repository
public interface CategoriaItemRepository extends JpaRepository<CategoriaItem, Long> {

	Optional<CategoriaItem> findByNomeIgnoreCase(String nome);

	List<CategoriaItem> findByAtivaTrue();

	Optional<CategoriaItem> findByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
