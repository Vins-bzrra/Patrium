package com.vins.patrium.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.vins.patrium.dto.resposta.DocumentoTransferenciaRespostaDTO;
import com.vins.patrium.entity.DocumentoTransferencia;
import com.vins.patrium.entity.ParteTermo;

@Repository
public interface DocumentoTransferenciaRepository extends JpaRepository<DocumentoTransferencia, Long> {

	List<DocumentoTransferencia> findByTransferenciaId(Long transferenciaId);

	Optional<DocumentoTransferencia> findByTransferenciaIdAndParte(Long transferenciaId, ParteTermo parte);

	/** Metadados sem carregar o conteúdo binário, para montar listagens. */
	@Query("""
			select new com.vins.patrium.dto.resposta.DocumentoTransferenciaRespostaDTO(
				d.transferencia.id, d.origem, d.nomeArquivo, d.criadoEm,
				concat(e.name, ' ', e.lastName),
				concat(a.name, ' ', a.lastName), d.dataAssinatura, d.hashSha256,
				case when a.userRole = com.vins.patrium.entity.UserRole.USER then false else true end, d.parte)
			from DocumentoTransferencia d
			join d.enviadoPor e
			left join d.assinadoPor a
			where d.transferencia.id in :transferenciaIds
			""")
	List<DocumentoTransferenciaRespostaDTO> buscarMetadados(Collection<Long> transferenciaIds);
}
