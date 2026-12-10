package com.bolivar.alumbrado.datos;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Drawing;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Picture;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;

import com.bolivar.alumbrado.modelo.FuenteInformacion;
import com.bolivar.alumbrado.servicio.ResumenAnualMunicipio;
import com.bolivar.alumbrado.servicio.ResumenMunicipioPeriodo;
import com.bolivar.alumbrado.servicio.ServicioAnalisisAlumbrado;
import com.bolivar.alumbrado.vista.EstilosUI;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

public class GeneradorReportes { // Clase que se encarga de generar reportes en diferentes formatos (PDF, Excel, CSV) a partir de los datos de facturación de alumbrado público por municipio y periodo

    public void exportarResumenCSV(List<ResumenMunicipioPeriodo> resumen, String rutaDestino) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(rutaDestino), StandardCharsets.UTF_8))) {

            writer.write("codigo_dane;municipio;anio_inicial;anio_final;facturacion_inicial;facturacion_final;total_periodo;promedio_anual;vigencias_validas;variacion_acumulada;participacion_grupo");
            writer.newLine();

            for (ResumenMunicipioPeriodo r : resumen) {
                String valIni = Double.isNaN(r.getValorAnioInicial()) ? "Sin datos" : String.format(Locale.US, "%.2f", r.getValorAnioInicial());
                String valFin = Double.isNaN(r.getValorAnioFinal()) ? "Sin datos" : String.format(Locale.US, "%.2f", r.getValorAnioFinal());

                writer.write(String.format(Locale.US,
                        "%s;%s;%d;%d;%s;%s;%.2f;%.2f;%d;%s;%.2f%%",
                        r.getMunicipio().getCodigoDane(),
                        r.getMunicipio().getNombre(),
                        r.getAnioInicialConsultado(),
                        r.getAnioFinalConsultado(),
                        valIni,
                        valFin,
                        r.getTotalAcumuladoPeriodo(),
                        r.getPromedioAnual(),
                        r.getVigenciasValidas(),
                        r.getVariacionAcumuladaFormateada(),
                        r.getParticipacionGrupoPorcentaje()
                ));
                writer.newLine();
            }
        }
    }

    public void exportarResumenExcel(
            ServicioAnalisisAlumbrado servicio,
            List<ResumenMunicipioPeriodo> resumen,
            FuenteInformacion fuente,
            int anioInicio,
            int anioFin,
            String rutaDestino) throws IOException {

        try (Workbook wb = new XSSFWorkbook()) {
            // Estilo de encabezado azul petróleo
            CellStyle estiloHeader = wb.createCellStyle();
            estiloHeader.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
            estiloHeader.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font fontHeader = wb.createFont();
            fontHeader.setBold(true);
            fontHeader.setColor(IndexedColors.WHITE.getIndex());
            estiloHeader.setFont(fontHeader);

            CellStyle estiloMoneda = wb.createCellStyle();
            estiloMoneda.setDataFormat(wb.createDataFormat().getFormat("$#,##0"));

            // =========================================================================
            // HOJA 1: RESUMEN COMPARATIVO POR MUNICIPIO
            // =========================================================================
            Sheet hoja = wb.createSheet("Resumen Alumbrado Bolívar");

            Row rTitulo = hoja.createRow(0);
            rTitulo.createCell(0).setCellValue("Reporte de Análisis - Facturación Alumbrado Público Bolívar (" + anioInicio + " – " + anioFin + ")");

            Row rFuente = hoja.createRow(1);
            rFuente.createCell(0).setCellValue("Fuente: " + fuente.getNombreReporte() + " | Generado: "
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));

            String[] headers = {
                "Código DANE", "Municipio", "Año Inicial", "Año Final",
                "Facturación Inicial ($)", "Facturación Final ($)", "Total Período ($)",
                "Promedio Anual ($)", "Vigencias Válidas", "Variación Acumulada", "Participación (%)"
            };

            Row headerRow = hoja.createRow(3);
            for (int i = 0; i < headers.length; i++) {
                Cell c = headerRow.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(estiloHeader);
            }

            int filaIdx = 4;
            for (ResumenMunicipioPeriodo r : resumen) {
                Row row = hoja.createRow(filaIdx++);
                row.createCell(0).setCellValue(r.getMunicipio().getCodigoDane());
                row.createCell(1).setCellValue(r.getMunicipio().getNombre());
                row.createCell(2).setCellValue(r.getAnioInicialConsultado());
                row.createCell(3).setCellValue(r.getAnioFinalConsultado());

                escribirCeldaMonedaOSinDatos(row.createCell(4), r.getValorAnioInicial(), estiloMoneda);
                escribirCeldaMonedaOSinDatos(row.createCell(5), r.getValorAnioFinal(), estiloMoneda);

                Cell cTotal = row.createCell(6);
                cTotal.setCellValue(r.getTotalAcumuladoPeriodo());
                cTotal.setCellStyle(estiloMoneda);

                Cell cProm = row.createCell(7);
                cProm.setCellValue(r.getPromedioAnual());
                cProm.setCellStyle(estiloMoneda);

                row.createCell(8).setCellValue(r.getVigenciasValidas());
                row.createCell(9).setCellValue(r.getVariacionAcumuladaFormateada());
                row.createCell(10).setCellValue(r.getParticipacionGrupoPorcentaje());
            }

            for (int i = 0; i < headers.length; i++) {
                hoja.autoSizeColumn(i);
            }

            // =========================================================================
            // HOJA 2: TABLA MATRIZ EVOLUCIÓN ANUAL + GRÁFICOS (ANÁLISIS GRÁFICO)
            // =========================================================================
            Sheet hojaGraficos = wb.createSheet("Análisis Gráfico y Evolución");

            Row titG = hojaGraficos.createRow(0);
            titG.createCell(0).setCellValue("Evolución Anual de Facturación por Municipio ($) (" + anioInicio + " – " + anioFin + ")");

            Row headG = hojaGraficos.createRow(2);
            Cell cMuniH = headG.createCell(0);
            cMuniH.setCellValue("Municipio");
            cMuniH.setCellStyle(estiloHeader);

            int colIdx = 1;
            for (int y = anioInicio; y <= anioFin; y++) {
                Cell cy = headG.createCell(colIdx++);
                cy.setCellValue(y);
                cy.setCellStyle(estiloHeader);
            }
            Cell cTotH = headG.createCell(colIdx);
            cTotH.setCellValue("Total Período ($)");
            cTotH.setCellStyle(estiloHeader);

            int filaG = 3;
            for (ResumenMunicipioPeriodo r : resumen) {
                String muni = r.getMunicipio().getNombre();
                Map<Integer, Double> mapaAnual = servicio.calcularEvolucionAnualMunicipio(muni, anioInicio, anioFin)
                        .stream()
                        .collect(Collectors.toMap(ResumenAnualMunicipio::getAnio, ResumenAnualMunicipio::getFacturacionTotal));

                Row rowG = hojaGraficos.createRow(filaG++);
                rowG.createCell(0).setCellValue(muni);

                int c = 1;
                for (int y = anioInicio; y <= anioFin; y++) {
                    Double val = mapaAnual.get(y);
                    Cell cellVal = rowG.createCell(c++);
                    if (val != null) {
                        cellVal.setCellValue(val);
                        cellVal.setCellStyle(estiloMoneda);
                    } else {
                        cellVal.setCellValue("Sin datos");
                    }
                }
                Cell cellTot = rowG.createCell(c);
                cellTot.setCellValue(r.getTotalAcumuladoPeriodo());
                cellTot.setCellStyle(estiloMoneda);
            }

            for (int i = 0; i <= colIdx; i++) {
                hojaGraficos.autoSizeColumn(i);
            }

            // Incrustar las 2 gráficas debajo de la tabla
            BufferedImage[] imagenesGraficos = generarImagenesGraficos(servicio, resumen, anioInicio, anioFin);
            Drawing<?> drawing = hojaGraficos.createDrawingPatriarch();
            CreationHelper helper = wb.getCreationHelper();

            for (int i = 0; i < imagenesGraficos.length; i++) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(imagenesGraficos[i], "png", baos);
                int picIdx = wb.addPicture(baos.toByteArray(), Workbook.PICTURE_TYPE_PNG);

                ClientAnchor anchor = helper.createClientAnchor();
                anchor.setCol1(i == 0 ? 0 : 7);
                anchor.setRow1(filaG + 2);
                Picture pic = drawing.createPicture(anchor, picIdx);
                pic.resize(0.85);
            }

            try (FileOutputStream fos = new FileOutputStream(rutaDestino)) {
                wb.write(fos);
            }
        }
    }

    public void exportarInformePDF(
            ServicioAnalisisAlumbrado servicio,
            List<ResumenMunicipioPeriodo> resumen,
            List<String> hallazgosFaltantes,
            FuenteInformacion fuente,
            int anioInicio,
            int anioFin,
            String rutaDestino) throws Exception {

        try (Document document = new Document(PageSize.LETTER.rotate(), 32, 32, 32, 32)) {
            PdfWriter.getInstance(document, new FileOutputStream(rutaDestino));
            document.open();

            com.lowagie.text.Font fTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, new Color(19, 49, 92));
            com.lowagie.text.Font fSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(20, 83, 105));
            com.lowagie.text.Font fTexto = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Color.BLACK);
            com.lowagie.text.Font fTablaChica = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.BLACK);
            com.lowagie.text.Font fHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE);
            com.lowagie.text.Font fHeaderChica = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.WHITE);

            // =========================================================================
            // PÁGINA 1: RESUMEN COMPARATIVO POR MUNICIPIO
            // =========================================================================
            Paragraph titulo = new Paragraph("Informe Analítico: Alumbrado Público en Bolívar (" + anioInicio + " – " + anioFin + ")", fTitulo);
            titulo.setSpacingAfter(4);
            document.add(titulo);

            String fechaGen = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            Paragraph meta = new Paragraph(
                    "Fuente oficial: " + fuente.getNombreReporte() + " (" + fuente.getEntidadResponsable() + ")\n" +
                    "URL de origen: " + fuente.getUrlOrigen() + "   |   Fecha de generación: " + fechaGen,
                    fTexto
            );
            meta.setSpacingAfter(10);
            document.add(meta);

            PdfPTable tabla = new PdfPTable(8);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{1.1f, 2.3f, 1.8f, 1.8f, 2.0f, 1.8f, 1.5f, 1.2f});

            String[] columnas = {
                "Código", "Municipio", "Fact. Inicial", "Fact. Final",
                "Total Período", "Promedio Anual", "Var. Acum.", "Part. %"
            };

            for (String col : columnas) {
                PdfPCell cell = new PdfPCell(new Phrase(col, fHeaderTabla));
                cell.setBackgroundColor(new Color(20, 83, 105));
                cell.setPadding(5);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                tabla.addCell(cell);
            }

            for (ResumenMunicipioPeriodo r : resumen) {
                String factIni = Double.isNaN(r.getValorAnioInicial()) ? "Sin datos" : EstilosUI.formatearMoneda(r.getValorAnioInicial());
                String factFin = Double.isNaN(r.getValorAnioFinal()) ? "Sin datos" : EstilosUI.formatearMoneda(r.getValorAnioFinal());

                tabla.addCell(crearCeldaPDF(r.getMunicipio().getCodigoDane(), fTexto, Element.ALIGN_CENTER));
                tabla.addCell(crearCeldaPDF(r.getMunicipio().getNombre(), fTexto, Element.ALIGN_LEFT));
                tabla.addCell(crearCeldaPDF(factIni, fTexto, Element.ALIGN_RIGHT));
                tabla.addCell(crearCeldaPDF(factFin, fTexto, Element.ALIGN_RIGHT));
                tabla.addCell(crearCeldaPDF(EstilosUI.formatearMoneda(r.getTotalAcumuladoPeriodo()), fTexto, Element.ALIGN_RIGHT));
                tabla.addCell(crearCeldaPDF(EstilosUI.formatearMoneda(r.getPromedioAnual()), fTexto, Element.ALIGN_RIGHT));
                tabla.addCell(crearCeldaPDF(r.getVariacionAcumuladaFormateada(), fTexto, Element.ALIGN_RIGHT));
                tabla.addCell(crearCeldaPDF(String.format("%.2f%%", r.getParticipacionGrupoPorcentaje()), fTexto, Element.ALIGN_RIGHT));
            }

            tabla.setSpacingAfter(12);
            document.add(tabla);

            // Advertencias de datos faltantes
            Paragraph secNotas = new Paragraph("Advertencias Metodológicas y Cobertura de Datos (RF-11)", fSubtitulo);
            secNotas.setSpacingAfter(4);
            document.add(secNotas);

            StringBuilder notas = new StringBuilder();
            notas.append("• Alcance de la variable: Los valores corresponden exclusivamente a la facturación por consumo de energía eléctrica destinada al alumbrado público reportada en el SUI.\n");
            for (String h : hallazgosFaltantes) {
                notas.append("• ").append(h).append("\n");
            }
            document.add(new Paragraph(notas.toString(), fTexto));

            // =========================================================================
            // PÁGINA 2: TABLA MATRIZ EVOLUCIÓN ANUAL + GRÁFICAS DEL ANÁLISIS GRÁFICO
            // =========================================================================
            document.newPage();

            Paragraph titPag2 = new Paragraph("Análisis Gráfico y Evolución Anual por Municipio (" + anioInicio + " – " + anioFin + ")", fTitulo);
            titPag2.setSpacingAfter(4);
            document.add(titPag2);

            Paragraph subPag2 = new Paragraph("Facturación anual reportada en millones de pesos ($ COP) y comparativa visual del grupo:", fTexto);
            subPag2.setSpacingAfter(8);
            document.add(subPag2);

            int numAnios = (anioFin - anioInicio) + 1;
            PdfPTable tablaMatriz = new PdfPTable(numAnios + 2);
            tablaMatriz.setWidthPercentage(100);

            float[] anchos = new float[numAnios + 2];
            anchos[0] = 2.4f;
            for (int i = 1; i <= numAnios; i++) anchos[i] = 1.0f;
            anchos[numAnios + 1] = 1.5f;
            tablaMatriz.setWidths(anchos);

            PdfPCell cMuni = new PdfPCell(new Phrase("Municipio", fHeaderChica));
            cMuni.setBackgroundColor(new Color(20, 83, 105));
            cMuni.setPadding(4);
            tablaMatriz.addCell(cMuni);

            for (int y = anioInicio; y <= anioFin; y++) {
                PdfPCell cy = new PdfPCell(new Phrase(String.valueOf(y), fHeaderChica));
                cy.setBackgroundColor(new Color(20, 83, 105));
                cy.setPadding(4);
                cy.setHorizontalAlignment(Element.ALIGN_CENTER);
                tablaMatriz.addCell(cy);
            }

            PdfPCell cTot = new PdfPCell(new Phrase("Total ($M)", fHeaderChica));
            cTot.setBackgroundColor(new Color(30, 107, 82));
            cTot.setPadding(4);
            cTot.setHorizontalAlignment(Element.ALIGN_CENTER);
            tablaMatriz.addCell(cTot);

            for (ResumenMunicipioPeriodo r : resumen) {
                String muni = r.getMunicipio().getNombre();
                Map<Integer, Double> mapaAnual = servicio.calcularEvolucionAnualMunicipio(muni, anioInicio, anioFin)
                        .stream()
                        .collect(Collectors.toMap(ResumenAnualMunicipio::getAnio, ResumenAnualMunicipio::getFacturacionTotal));

                tablaMatriz.addCell(crearCeldaPDF(muni, fTablaChica, Element.ALIGN_LEFT));
                for (int y = anioInicio; y <= anioFin; y++) {
                    Double val = mapaAnual.get(y);
                    String txt = (val != null) ? String.format(Locale.forLanguageTag("es-CO"), "%,.1fM", val / 1_000_000.0) : "—";
                    tablaMatriz.addCell(crearCeldaPDF(txt, fTablaChica, Element.ALIGN_RIGHT));
                }
                String txtTot = String.format(Locale.forLanguageTag("es-CO"), "%,.1fM", r.getTotalAcumuladoPeriodo() / 1_000_000.0);
                tablaMatriz.addCell(crearCeldaPDF(txtTot, fTablaChica, Element.ALIGN_RIGHT));
            }

            tablaMatriz.setSpacingAfter(12);
            document.add(tablaMatriz);

            // Tabla invisible de 2 columnas para colocar las 2 gráficas lado a lado
            BufferedImage[] imagenesGraficos = generarImagenesGraficos(servicio, resumen, anioInicio, anioFin);
            PdfPTable gridGraficos = new PdfPTable(2);
            gridGraficos.setWidthPercentage(100);
            gridGraficos.setWidths(new float[]{1f, 1f});

            for (BufferedImage imgBuf : imagenesGraficos) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(imgBuf, "png", baos);
                Image imgPdf = Image.getInstance(baos.toByteArray());
                imgPdf.scaleToFit(355, 220);

                PdfPCell cellImg = new PdfPCell(imgPdf, true);
                cellImg.setBorder(PdfPCell.BOX);
                cellImg.setBorderColor(new Color(224, 230, 237));
                cellImg.setPadding(6);
                gridGraficos.addCell(cellImg);
            }

            document.add(gridGraficos);
        }
    }

    private void escribirCeldaMonedaOSinDatos(Cell cell, double valor, CellStyle estiloMoneda) {
        if (Double.isNaN(valor)) {
            cell.setCellValue("Sin datos");
        } else {
            cell.setCellValue(valor);
            cell.setCellStyle(estiloMoneda);
        }
    }

    private PdfPCell crearCeldaPDF(String texto, com.lowagie.text.Font fuente, int alineacion) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, fuente));
        cell.setPadding(4);
        cell.setHorizontalAlignment(alineacion);
        cell.setBorderColor(new Color(224, 230, 237));
        return cell;
    }

    private BufferedImage[] generarImagenesGraficos(
            ServicioAnalisisAlumbrado servicio,
            List<ResumenMunicipioPeriodo> ranking,
            int anioInicio,
            int anioFin) {

        // 1. Gráfico de líneas (Evolución anual)
        DefaultCategoryDataset datasetLineas = new DefaultCategoryDataset();
        for (ResumenMunicipioPeriodo r : ranking) {
            String muni = r.getMunicipio().getNombre();
            for (ResumenAnualMunicipio a : servicio.calcularEvolucionAnualMunicipio(muni, anioInicio, anioFin)) {
                datasetLineas.addValue(a.getFacturacionTotal() / 1_000_000.0, muni, String.valueOf(a.getAnio()));
            }
        }

        JFreeChart lineChart = ChartFactory.createLineChart(
                "Evolución anual (" + anioInicio + " – " + anioFin + ")",
                "Vigencia",
                "Millones de pesos ($)",
                datasetLineas,
                PlotOrientation.VERTICAL,
                true, false, false
        );
        lineChart.setBackgroundPaint(Color.WHITE);
        CategoryPlot plotLineas = lineChart.getCategoryPlot();
        plotLineas.setBackgroundPaint(Color.WHITE);
        plotLineas.setRangeGridlinePaint(new Color(225, 230, 235));

        LineAndShapeRenderer lineRenderer = (LineAndShapeRenderer) plotLineas.getRenderer();
        lineRenderer.setDefaultShapesVisible(true);
        lineRenderer.setDefaultStroke(new BasicStroke(2.0f));

        // 2. Gráfico de barras (Comparación acumulada)
        DefaultCategoryDataset datasetBarras = new DefaultCategoryDataset();
        for (ResumenMunicipioPeriodo r : ranking) {
            datasetBarras.addValue(r.getTotalAcumuladoPeriodo() / 1_000_000.0, "Facturación", r.getMunicipio().getNombre());
        }

        String tituloBarras = (anioInicio == anioFin)
                ? "Comparación entre municipios (" + anioInicio + ")"
                : "Facturación acumulada (" + anioInicio + " – " + anioFin + ")";

        JFreeChart barChart = ChartFactory.createBarChart(
                tituloBarras,
                "Municipio",
                "Millones de pesos ($)",
                datasetBarras,
                PlotOrientation.VERTICAL,
                false, false, false
        );
        barChart.setBackgroundPaint(Color.WHITE);
        CategoryPlot plotBarras = barChart.getCategoryPlot();
        plotBarras.setBackgroundPaint(Color.WHITE);
        plotBarras.setRangeGridlinePaint(new Color(225, 230, 235));
        plotBarras.getDomainAxis().setCategoryLabelPositions(CategoryLabelPositions.UP_45);

        BarRenderer barRenderer = (BarRenderer) plotBarras.getRenderer();
        barRenderer.setSeriesPaint(0, EstilosUI.KPI_AZUL);

        return new BufferedImage[]{
            lineChart.createBufferedImage(760, 420),
            barChart.createBufferedImage(760, 420)
        };
    }
}