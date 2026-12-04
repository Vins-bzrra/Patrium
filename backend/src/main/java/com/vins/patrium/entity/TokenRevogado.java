package com.vins.patrium.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "token_revogado")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TokenRevogado {

    /** SHA-256 (hex) do JWT; o token em si nunca é gravado. */
    @Id
    @Column(length = 64)
    private String hash;

    /** A partir daqui o token já não seria aceito nem para renovação, então o registro pode sair. */
    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;
}
