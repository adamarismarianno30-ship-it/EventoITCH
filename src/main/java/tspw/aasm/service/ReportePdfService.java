package tspw.aasm.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.io.InputStream;
import org.springframework.stereotype.Service;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import tspw.aasm.dto.ReporteAsistenciaDTO;

@Service
public class ReportePdfService {

    public byte[] generarPdf(List<ReporteAsistenciaDTO> resultados, LocalDate desde,
            LocalDate hasta, String nombreEvento) {
        try {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            Document documento = new Document(PageSize.LETTER, 48, 48, 105, 92);
            PdfWriter escritor = PdfWriter.getInstance(documento, salida);
            try (InputStream imagen = getClass().getResourceAsStream("/static/imagenes/hoja_membretada.png")) {
                if (imagen == null) throw new IllegalStateException("No se encontró la hoja membretada institucional.");
                escritor.setPageEvent(new MembretePdfEvent(imagen.readAllBytes()));
            }
            documento.open();

            Font subtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(50, 65, 75));
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font pequeno = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);

            Paragraph sistema = new Paragraph("EventoITCH | Reporte de asistencia de estudiantes", subtitulo);
            sistema.setAlignment(Element.ALIGN_CENTER);
            sistema.setSpacingAfter(12);
            documento.add(sistema);

            documento.add(new Paragraph("Periodo: " + desde + " al " + hasta, normal));
            if (nombreEvento != null && !nombreEvento.isBlank()) {
                documento.add(new Paragraph("Evento: " + nombreEvento, normal));
            }
            documento.add(new Paragraph(" "));

            PdfPTable tabla = new PdfPTable(new float[] { 4.0f, 1.4f });
            tabla.setWidthPercentage(100);
            agregarCelda(tabla, "Evento", true);
            agregarCelda(tabla, "Estudiantes", true);
            long total = 0;
            for (ReporteAsistenciaDTO fila : resultados) {
                agregarCelda(tabla, fila.getNombreEvento(), false);
                agregarCelda(tabla, String.valueOf(fila.getTotalEstudiantes()), false);
                total += fila.getTotalEstudiantes() == null ? 0 : fila.getTotalEstudiantes();
            }
            agregarCelda(tabla, "TOTAL", true);
            agregarCelda(tabla, String.valueOf(total), true);
            documento.add(tabla);

            if (!resultados.isEmpty()) {
                Paragraph tituloGrafica = new Paragraph("Distribución de estudiantes por evento", subtitulo);
                tituloGrafica.setAlignment(Element.ALIGN_CENTER);
                tituloGrafica.setSpacingBefore(16);
                tituloGrafica.setSpacingAfter(8);
                documento.add(tituloGrafica);
                Image grafica = crearGrafica(resultados);
                grafica.scaleToFit(500, 215);
                grafica.setAlignment(Element.ALIGN_CENTER);
                documento.add(grafica);
            }

            Paragraph nota = new Paragraph("El conteo corresponde a estudiantes distintos con asistencia registrada por evento dentro del periodo consultado.", pequeno);
            nota.setSpacingBefore(14);
            documento.add(nota);
            Paragraph pie = new Paragraph("Reporte generado por el sistema EventoITCH.", pequeno);
            pie.setAlignment(Element.ALIGN_CENTER);
            pie.setSpacingBefore(20);
            documento.add(pie);

            documento.close();
            return salida.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("No fue posible generar el PDF del reporte.", e);
        }
    }

    /** Genera una gráfica de pastel como imagen para incrustarla en el PDF. */
    private Image crearGrafica(List<ReporteAsistenciaDTO> resultados) throws Exception {
        long total = resultados.stream()
                .mapToLong(r -> r.getTotalEstudiantes() == null ? 0 : r.getTotalEstudiantes())
                .sum();
        if (total <= 0) {
            BufferedImage vacia = new BufferedImage(500, 160, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = vacia.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, vacia.getWidth(), vacia.getHeight());
            g.setColor(Color.DARK_GRAY);
            g.drawString("Sin datos para representar", 170, 85);
            g.dispose();
            return Image.getInstance(vacia, null);
        }

        int cantidad = resultados.size();
        int columnasLeyenda = cantidad > 8 ? 2 : 1;
        int filasLeyenda = (cantidad + columnasLeyenda - 1) / columnasLeyenda;
        int ancho = columnasLeyenda == 2 ? 900 : 650;
        int alto = Math.max(250, 70 + filasLeyenda * 25);
        BufferedImage lienzo = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = lienzo.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);

        Color[] colores = {
                new Color(44, 92, 130), new Color(67, 132, 116),
                new Color(224, 164, 74), new Color(130, 105, 160),
                new Color(190, 103, 93), new Color(91, 139, 177),
                new Color(153, 166, 91), new Color(190, 143, 76),
                new Color(118, 126, 145), new Color(170, 115, 148)
        };
        int diametro = 185;
        int xPastel = 28;
        int yPastel = (alto - diametro) / 2;
        int anguloInicio = 0;
        for (int i = 0; i < cantidad; i++) {
            long valor = resultados.get(i).getTotalEstudiantes() == null
                    ? 0 : resultados.get(i).getTotalEstudiantes();
            int angulo = i == cantidad - 1 ? 360 - anguloInicio
                    : (int) Math.round(valor * 360.0 / total);
            g.setColor(colores[i % colores.length]);
            g.fill(new Arc2D.Double(xPastel, yPastel, diametro, diametro,
                    anguloInicio, angulo, Arc2D.PIE));
            anguloInicio += angulo;
        }
        g.setColor(Color.WHITE);
        g.drawOval(xPastel, yPastel, diametro, diametro);

        int anchoColumna = columnasLeyenda == 2 ? 320 : 400;
        for (int i = 0; i < cantidad; i++) {
            int columna = i / filasLeyenda;
            int fila = i % filasLeyenda;
            int x = 250 + columna * anchoColumna;
            int y = 44 + fila * 25;
            g.setColor(colores[i % colores.length]);
            g.fillRect(x, y - 11, 12, 12);
            g.setColor(Color.DARK_GRAY);
            String nombre = resultados.get(i).getNombreEvento() == null
                    ? "Evento" : resultados.get(i).getNombreEvento();
            if (nombre.length() > 34) nombre = nombre.substring(0, 31) + "...";
            long valor = resultados.get(i).getTotalEstudiantes() == null
                    ? 0 : resultados.get(i).getTotalEstudiantes();
            g.drawString(nombre + " (" + valor + ")", x + 19, y);
        }
        g.dispose();
        return Image.getInstance(lienzo, null);
    }

    private void agregarCelda(PdfPTable tabla, String valor, boolean encabezado) {
        PdfPCell celda = new PdfPCell(new Phrase(valor == null ? "—" : valor,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9,
                        encabezado ? Color.WHITE : Color.DARK_GRAY)));
        celda.setPadding(7);
        if (encabezado) celda.setBackgroundColor(new Color(47, 74, 96));
        tabla.addCell(celda);
    }
}
