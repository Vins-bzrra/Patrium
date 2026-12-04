package com.vins.patrium.entity;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Termo de transferência. Sempre persistido como PDF: o gerado pela aplicação (que precisa
 * ser assinado por quem recebe) ou o enviado pelo usuário (PDF ou imagens convertidas),
 * que já representa um termo assinado fisicamente.
 */
@Entity
@Table(name = "documento_transferencia")
@Getter
@Setter
@NoArgsConstructor
public class DocumentoTransferencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Uma transferência pode ter um termo por parte que recebe (ver {@link ParteTermo}). */
    @ManyToOne
    @JoinColumn(name = "transferencia_id", referencedColumnName = "id", nullable = false)
    private Transferencia transferencia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ParteTermo parte = ParteTermo.RECEBEDOR_ENTREGA;

    /** Unidade cujos usuários podem assinar este termo. */
    @ManyToOne
    @JoinColumn(name = "unidade_signataria_id", referencedColumnName = "id")
    private UnidadeOrganizacional unidadeSignataria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrigemDocumento origem;

    @Column(nullable = false)
    private String nomeArquivo;

    @Column(nullable = false)
    private byte[] conteudo;

    @Column
    private byte[] assinaturaRecebedor;

    @ManyToOne
    @JoinColumn(name = "assinado_por_id", referencedColumnName = "id")
    private Users assinadoPor;

    @Column
    private LocalDateTime dataAssinatura;

    /** SHA-256 (hex) do PDF final, após a assinatura digital PAdES. Não nulo = assinado com certificado interno. */
    @Column(name = "hash_sha256", length = 64)
    private String hashSha256;

    @ManyToOne
    @JoinColumn(name = "enviado_por_id", referencedColumnName = "id", nullable = false)
    private Users enviadoPor;

    @Column(nullable = false)
    private LocalDateTime criadoEm;

    public boolean isAptoParaRecebimento() {
        return origem == OrigemDocumento.UPLOAD || dataAssinatura != null;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null || getClass() != obj.getClass())
            return false;
        return Objects.equals(id, ((DocumentoTransferencia) obj).id);
    }
}
