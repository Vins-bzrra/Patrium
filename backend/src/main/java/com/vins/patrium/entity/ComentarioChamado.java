package com.vins.patrium.entity;

import java.time.LocalDateTime;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Linha do histórico de um chamado: tanto comentários digitados por pessoas quanto
 * entradas automáticas de mudança de status (mesma tabela, diferenciadas por "tipo",
 * para evitar duplicar o conceito de "linha do tempo" em duas entidades separadas).
 */
@Entity
@Table(name = "comentario_chamado")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ComentarioChamado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "chamado_id", referencedColumnName = "id", nullable = false)
    @JsonIgnore
    private Chamado chamado;

    @ManyToOne
    @JoinColumn(name = "autor_id", referencedColumnName = "id", nullable = false)
    private Users autor;

    @Column(nullable = false)
    private String texto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoComentarioChamado tipo;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        ComentarioChamado other = (ComentarioChamado) obj;
        return Objects.equals(id, other.id);
    }
}
