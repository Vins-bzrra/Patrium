package com.vins.patrium.entity;

import java.time.LocalDateTime;
import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(name = "movementHistory")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ItemMovementHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String previousOwner;

	@Column
	private String previousUnitLocation;

	@Column(nullable = false)
	private String newOwner;

	@Column
	private String newUnitLocation;

	@Column(nullable = false)
	private String movementType; 

	/** Detalhe do movimento, ex.: "substitui PAT-123" ou "substituído por PAT-456". */
	@Column(name = "observacao")
	private String observacao;

	@Column(nullable = false)
	private String nameUser;
	
	@Column(nullable = false)
	private String registrationUser;

	@Column(nullable = false)
	private LocalDateTime movementDateTime;

	@ManyToOne
	@JoinColumn(name = "item_id", referencedColumnName = "id")
	@JsonIgnore
	private Item item;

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
		ItemMovementHistory other = (ItemMovementHistory) obj;
		return Objects.equals(id, other.id);
	}
	
}
