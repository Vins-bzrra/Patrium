package com.vins.patrium.infraestrutura.pdf;

import java.io.ByteArrayOutputStream;

import org.springframework.stereotype.Component;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

@Component
public class GeradorPdf {

	public byte[] gerarPdfAPartirDeHtml(String html) {
		try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
			PdfRendererBuilder builder = new PdfRendererBuilder();
			builder.useFastMode();
			builder.withHtmlContent(html, null);
			builder.toStream(saida);
			builder.run();
			return saida.toByteArray();
		} catch (Exception e) {
			throw new RuntimeException("Falha ao gerar PDF a partir do HTML.", e);
		}
	}
}
