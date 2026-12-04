package com.vins.patrium.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import com.vins.patrium.entity.UserRole;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.ChamadoRepository;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.repository.TransferenciaRepository;

import lombok.AllArgsConstructor;

/** Busca global do cabeçalho. Cliente externo (USER) só encontra os próprios chamados. */
@Service
@AllArgsConstructor
public class BuscaService {

	private static final int POR_GRUPO = 6;

	private ItemRepository itemRepository;
	private TransferenciaRepository transferenciaRepository;
	private ChamadoRepository chamadoRepository;

	public Map<String, List<Map<String, Object>>> buscar(String q, Users user) {
		Map<String, List<Map<String, Object>>> resultado = new LinkedHashMap<>();
		String termo = q == null ? "" : q.trim();
		boolean numero = termo.matches("#?\\d+");
		if (termo.length() < 2 && !numero) {
			resultado.put("itens", List.of());
			resultado.put("transferencias", List.of());
			resultado.put("chamados", List.of());
			return resultado;
		}
		String like = "%" + termo.toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
		String termoId = termo.startsWith("#") ? termo.substring(1) : termo;
		boolean externo = user.getUserRole() == UserRole.USER;
		PageRequest pagina = PageRequest.of(0, POR_GRUPO);

		resultado.put("itens", externo ? List.of() : itemRepository.buscar(like, pagina).stream().map(i -> resultado(
				i.getPatrimonio(), i.getMarca() + " " + i.getModelo(),
				"Patrimônio " + i.getPatrimonio() + (i.getUnidadeResponsavel() != null ? " · " + i.getUnidadeResponsavel().getNome() : ""),
				i.getStatus().name(), "/inventario/" + i.getPatrimonio())).toList());

		resultado.put("transferencias", externo ? List.of() : transferenciaRepository.buscar(termoId, like, pagina).stream()
				.map(t -> resultado(String.valueOf(t.getId()), "Transferência #" + t.getId(),
						t.getItens().size() + " item(ns)" + (t.getUnidadeDestino() != null ? " → " + t.getUnidadeDestino().getNome() : ""),
						t.getStatus().name(), "/transferencias/" + t.getId()))
				.toList());

		resultado.put("chamados", chamadoRepository.buscar(termoId, like, externo ? user.getId() : null, pagina).stream()
				.map(c -> resultado(String.valueOf(c.getId()), "#" + c.getId() + " " + c.getTitulo(),
						c.getSolicitante() != null ? "Aberto por " + c.getSolicitante().getName() : "",
						c.getStatus().name(), "/chamados/" + c.getId()))
				.toList());
		return resultado;
	}

	private static Map<String, Object> resultado(String id, String titulo, String subtitulo, String status, String link) {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("id", id);
		m.put("titulo", titulo);
		m.put("subtitulo", subtitulo);
		m.put("status", status);
		m.put("link", link);
		return m;
	}
}
