package com.vins.patrium.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.vins.patrium.entity.ItemTransferencia;
import com.vins.patrium.entity.StatusTransferencia;

@Repository
public interface ItemTransferenciaRepository extends JpaRepository<ItemTransferencia, Long> {

	boolean existsByItem_IdAndTransferencia_StatusIn(Long itemId, List<StatusTransferencia> statusList);
}
