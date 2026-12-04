package com.vins.patrium.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.vins.patrium.entity.HistoricoInativacaoUsuario;

@Repository
public interface HistoricoInativacaoUsuarioRepository extends JpaRepository<HistoricoInativacaoUsuario, Long> {

	List<HistoricoInativacaoUsuario> findByDataHoraBetween(LocalDateTime dataInicial, LocalDateTime dataFinal);
}
