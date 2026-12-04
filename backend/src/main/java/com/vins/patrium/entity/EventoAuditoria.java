package com.vins.patrium.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Registro de auditoria cruzado entre entidades: permite reconstruir "quem fez o quê, quando"
 * em qualquer parte do sistema, sem depender apenas de logs de aplicação. Convive com os
 * mecanismos de histórico já específicos de cada módulo (ItemChange, ComentarioChamado,
 * ItemMovementHistory, HistoricoInativacaoUsuario) — este é o índice central e consultável
 * entre módulos, não uma substituição deles.
 *
 * O ator é guardado tanto por FK (para navegação) quanto por snapshot de matrícula/nome,
 * seguindo o mesmo padrão já usado em HistoricoInativacaoUsuario: o texto do evento não deve
 * mudar caso o usuário seja renomeado no futuro.
 */
@Entity
@Table(name = "evento_auditoria")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class EventoAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String tipoEntidade;

    @Column(nullable = false)
    private Long entidadeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AcaoAuditoria acao;

    @ManyToOne
    @JoinColumn(name = "ator_id", referencedColumnName = "id", nullable = false)
    private Users ator;

    @Column(nullable = false)
    private String atorMatricula;

    @Column(nullable = false)
    private String atorNome;

    @Column
    private String valorAnterior;

    @Column
    private String valorNovo;

    @Column(nullable = false)
    private String descricao;

    @Column(nullable = false)
    private LocalDateTime dataHora;
}
