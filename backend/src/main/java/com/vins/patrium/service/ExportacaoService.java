package com.vins.patrium.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import com.vins.patrium.dto.ExportacaoDTO;
import com.vins.patrium.infraestrutura.pdf.GeradorPdf;

import lombok.AllArgsConstructor;

/** Renderiza em Excel (.xlsx) ou PDF a tabela de um relatório já calculado pelo frontend. */
@Service
@AllArgsConstructor
public class ExportacaoService {

	private static final int MAX_LINHAS = 50_000;
	private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	private GeradorPdf geradorPdf;
	private ParametroService parametroService;

	public byte[] excel(ExportacaoDTO dto) {
		validar(dto);
		try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
			Sheet planilha = workbook.createSheet(nomeDaAba(dto.getTitulo()));

			CellStyle estiloCabecalho = workbook.createCellStyle();
			Font negrito = workbook.createFont();
			negrito.setBold(true);
			estiloCabecalho.setFont(negrito);

			Row cabecalho = planilha.createRow(0);
			for (int c = 0; c < dto.getColunas().size(); c++) {
				Cell cell = cabecalho.createCell(c);
				cell.setCellValue(dto.getColunas().get(c));
				cell.setCellStyle(estiloCabecalho);
			}

			for (int l = 0; l < dto.getLinhas().size(); l++) {
				Row row = planilha.createRow(l + 1);
				List<Object> linha = dto.getLinhas().get(l);
				for (int c = 0; c < linha.size(); c++) {
					Object valor = linha.get(c);
					Cell cell = row.createCell(c);
					if (valor instanceof Number numero) {
						cell.setCellValue(numero.doubleValue());
					} else {
						cell.setCellValue(valor == null ? "" : valor.toString());
					}
				}
			}

			planilha.createFreezePane(0, 1);
			for (int c = 0; c < dto.getColunas().size(); c++) {
				planilha.setColumnWidth(c, Math.min(60, larguraDaColuna(dto, c) + 2) * 256);
			}

			workbook.write(saida);
			return saida.toByteArray();
		} catch (IOException e) {
			throw new RuntimeException("Falha ao gerar o Excel.", e);
		}
	}

	public byte[] pdf(ExportacaoDTO dto) {
		validar(dto);
		boolean paisagem = dto.getColunas().size() > 5;
		StringBuilder html = new StringBuilder();
		html.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\"/><style>")
				.append("@page { size: A4 ").append(paisagem ? "landscape" : "portrait").append("; margin: 14mm; }")
				.append("body { font-family: Helvetica, Arial, sans-serif; font-size: 10px; color: #222; }")
				.append("h1 { font-size: 16px; margin: 0 0 2px; } .sub { color: #666; margin: 0 0 12px; }")
				.append("table { width: 100%; border-collapse: collapse; } th, td { border: 1px solid #bbb; padding: 4px 6px; text-align: left; }")
				.append("th { background: #eee; } tr { page-break-inside: avoid; } thead { display: table-header-group; }")
				.append(".rodape { margin-top: 10px; color: #888; font-size: 9px; }")
				.append("</style></head><body>");
		html.append("<h1>").append(esc(dto.getTitulo())).append("</h1>");
		if (dto.getSubtitulo() != null && !dto.getSubtitulo().isBlank()) {
			html.append("<p class=\"sub\">").append(esc(dto.getSubtitulo())).append("</p>");
		}
		html.append("<table><thead><tr>");
		for (String coluna : dto.getColunas()) {
			html.append("<th>").append(esc(coluna)).append("</th>");
		}
		html.append("</tr></thead><tbody>");
		for (List<Object> linha : dto.getLinhas()) {
			html.append("<tr>");
			for (Object valor : linha) {
				html.append("<td>").append(esc(valor == null ? "" : valor.toString())).append("</td>");
			}
			html.append("</tr>");
		}
		html.append("</tbody></table>");
		html.append("<p class=\"rodape\">").append(esc(parametroService.empresaNome())).append(" · gerado em ")
				.append(LocalDateTime.now().format(FORMATO)).append(" · ").append(dto.getLinhas().size()).append(" linha(s)</p>");
		html.append("</body></html>");
		return geradorPdf.gerarPdfAPartirDeHtml(html.toString());
	}

	private static void validar(ExportacaoDTO dto) {
		if (dto.getColunas() == null || dto.getColunas().isEmpty()) {
			throw new IllegalArgumentException("Informe as colunas do relatório.");
		}
		if (dto.getLinhas() == null) {
			dto.setLinhas(List.of());
		}
		if (dto.getLinhas().size() > MAX_LINHAS) {
			throw new IllegalArgumentException("O relatório tem mais de " + MAX_LINHAS + " linhas; refine os filtros.");
		}
		if (dto.getTitulo() == null || dto.getTitulo().isBlank()) {
			dto.setTitulo("Relatório");
		}
	}

	private static int larguraDaColuna(ExportacaoDTO dto, int coluna) {
		int largura = dto.getColunas().get(coluna).length();
		for (List<Object> linha : dto.getLinhas()) {
			if (coluna < linha.size() && linha.get(coluna) != null) {
				largura = Math.max(largura, linha.get(coluna).toString().length());
			}
		}
		return largura;
	}

	private static String nomeDaAba(String titulo) {
		String limpo = titulo.replaceAll("[\\\\/?*\\[\\]:]", " ").trim();
		return limpo.isEmpty() ? "Relatório" : limpo.substring(0, Math.min(31, limpo.length()));
	}

	private static String esc(String texto) {
		return HtmlUtils.htmlEscape(texto, "UTF-8");
	}
}
