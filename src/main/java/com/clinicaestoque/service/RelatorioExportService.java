package com.clinicaestoque.service;

import com.clinicaestoque.dto.relatorio.ItemRelatorioDTO;
import com.clinicaestoque.dto.relatorio.RelatorioResponse;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class RelatorioExportService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] exportarPdf(RelatorioResponse r) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try (PdfWriter writer = new PdfWriter(out);
             PdfDocument pdfDoc = new PdfDocument(writer);
             Document document = new Document(pdfDoc)) {

            document.add(new Paragraph("Relatorio - Clinica Estoque").setBold().setFontSize(16));
            document.add(new Paragraph("Periodo: " + r.periodoInicio().format(FMT) + " a " + r.periodoFim().format(FMT)));
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Resumo").setBold().setFontSize(13));
            document.add(new Paragraph("Entradas no periodo: " + r.entradasPeriodo() + " unidades"));
            document.add(new Paragraph("Saidas no periodo: " + r.saidasPeriodo() + " unidades"));
            document.add(new Paragraph("Valor investido: R$ " + r.valorInvestido()));
            document.add(new Paragraph("Faturamento estimado: R$ " + r.valorFaturado()));
            document.add(new Paragraph("Lucro estimado: R$ " + r.lucroEstimado()));
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Detalhamento por produto").setBold().setFontSize(13));

            Table table = new Table(UnitValue.createPercentArray(new float[]{3, 1.3f, 1.6f, 1.6f, 1.6f, 1.2f}));
            table.setWidth(UnitValue.createPercentValue(100));
            for (String header : new String[]{"Produto", "Qtd.", "Faturado", "Custo", "Lucro", "Margem"}) {
                table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph(header).setBold()));
            }

            for (ItemRelatorioDTO item : r.itens()) {
                table.addCell(item.produtoNome());
                table.addCell(String.valueOf(item.quantidadeVendida()));
                table.addCell("R$ " + item.valorFaturado());
                table.addCell("R$ " + item.custoTotal());
                table.addCell("R$ " + item.lucro());
                table.addCell(item.margemPercentual() + "%");
            }

            if (r.itens().isEmpty()) {
                document.add(new Paragraph("Nenhuma saida registrada no periodo."));
            } else {
                document.add(table);
            }

        } catch (java.io.IOException e) {
            throw new RuntimeException("Erro ao gerar PDF.", e);
        }

        return out.toByteArray();
    }

    public byte[] exportarExcel(RelatorioResponse r) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Relatorio");

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            int rowIdx = 0;

            Row titulo = sheet.createRow(rowIdx++);
            titulo.createCell(0).setCellValue("Relatorio - Clinica Estoque");

            Row periodoRow = sheet.createRow(rowIdx++);
            periodoRow.createCell(0).setCellValue("Periodo: " + r.periodoInicio().format(FMT) + " a " + r.periodoFim().format(FMT));

            rowIdx++;

            String[][] resumo = {
                    {"Entradas no periodo", String.valueOf(r.entradasPeriodo())},
                    {"Saidas no periodo", String.valueOf(r.saidasPeriodo())},
                    {"Valor investido", "R$ " + r.valorInvestido()},
                    {"Faturamento estimado", "R$ " + r.valorFaturado()},
                    {"Lucro estimado", "R$ " + r.lucroEstimado()}
            };
            for (String[] linha : resumo) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(linha[0]);
                row.createCell(1).setCellValue(linha[1]);
            }

            rowIdx++;

            Row header = sheet.createRow(rowIdx++);
            String[] colunas = {"Produto", "Qtd. vendida", "Faturado", "Custo", "Lucro", "Margem (%)"};
            for (int i = 0; i < colunas.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(colunas[i]);
                cell.setCellStyle(headerStyle);
            }

            for (ItemRelatorioDTO item : r.itens()) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(item.produtoNome());
                row.createCell(1).setCellValue(item.quantidadeVendida());
                row.createCell(2).setCellValue(item.valorFaturado().doubleValue());
                row.createCell(3).setCellValue(item.custoTotal().doubleValue());
                row.createCell(4).setCellValue(item.lucro().doubleValue());
                row.createCell(5).setCellValue(item.margemPercentual().doubleValue());
            }

            for (int i = 0; i < colunas.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erro ao gerar Excel.", e);
        }
    }
}
