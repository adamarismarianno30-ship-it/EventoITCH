package tspw.aasm.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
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
import tspw.aasm.model.Constancia;

@Service
public class ConstanciaPdfService {

    @Value("${file.upload-dir}")
    private String uploadDirString;

    public byte[] generarPdf(Constancia constancia, double porcentajeAsistencia)
            throws DocumentException, IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.LETTER, 55, 55, 105, 95);
        PdfWriter escritor = PdfWriter.getInstance(documento, salida);
        try (InputStream membrete = getClass().getResourceAsStream("/static/imagenes/hoja_membretada.png")) {
            if (membrete == null) throw new IOException("No se encontró la hoja membretada institucional.");
            escritor.setPageEvent(new MembretePdfEvent(membrete.readAllBytes()));
        }
        documento.open();

        Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 19, new Color(42, 62, 82));
        Font texto = FontFactory.getFont(FontFactory.HELVETICA, 12, Color.DARK_GRAY);
        Font nombre = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, Color.BLACK);
        Font pequeno = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.GRAY);

        Paragraph sistema = new Paragraph("EventoITCH · Constancia de participación", texto);
        sistema.setAlignment(Element.ALIGN_CENTER);
        sistema.setSpacingAfter(22);
        documento.add(sistema);

        PdfPTable tabla = new PdfPTable(1);
        tabla.setWidthPercentage(100);
        PdfPCell celda = new PdfPCell(new Phrase("CONSTANCIA", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.WHITE)));
        celda.setBackgroundColor(new Color(47, 74, 96));
        celda.setPadding(12);
        celda.setHorizontalAlignment(Element.ALIGN_CENTER);
        tabla.addCell(celda);
        documento.add(tabla);

        Paragraph textoAcreditacion = new Paragraph("Se hace constar que:", texto);
        textoAcreditacion.setAlignment(Element.ALIGN_CENTER);
        textoAcreditacion.setSpacingBefore(35);
        textoAcreditacion.setSpacingAfter(12);
        documento.add(textoAcreditacion);

        String nombreCompleto = constancia.getUsuario().getNombre() + " " + constancia.getUsuario().getApellidos();
        Paragraph participante = new Paragraph(nombreCompleto, nombre);
        participante.setAlignment(Element.ALIGN_CENTER);
        participante.setSpacingAfter(15);
        documento.add(participante);

        Paragraph descripcion = new Paragraph("Participó en el evento institucional:", texto);
        descripcion.setAlignment(Element.ALIGN_CENTER);
        descripcion.setSpacingAfter(10);
        documento.add(descripcion);

        Paragraph evento = new Paragraph(constancia.getEvento().getTitulo(), titulo);
        evento.setAlignment(Element.ALIGN_CENTER);
        evento.setSpacingAfter(25);
        documento.add(evento);

        Paragraph asistencia = new Paragraph(
                String.format("Con una asistencia del %.2f%%, cumpliendo el mínimo requerido para este evento.", porcentajeAsistencia), texto);
        asistencia.setAlignment(Element.ALIGN_CENTER);
        asistencia.setSpacingAfter(25);
        documento.add(asistencia);

        PdfPTable datos = new PdfPTable(2);
        datos.setWidthPercentage(80);
        datos.setWidths(new float[] {1.0f, 1.6f});
        agregarFila(datos, "Folio único", constancia.getFolioUnico());
        agregarFila(datos, "Fecha de emisión", constancia.getFechaEmision().toLocalDate().toString());
        documento.add(datos);

        Paragraph pie = new Paragraph("Documento generado electrónicamente por EventoITCH. La validez puede verificarse con el folio único.", pequeno);
        pie.setAlignment(Element.ALIGN_CENTER);
        pie.setSpacingBefore(38);
        documento.add(pie);
        documento.close();
        return salida.toByteArray();
    }

    private void agregarFila(PdfPTable tabla, String etiqueta, String valor) {
        PdfPCell izquierda = new PdfPCell(new Phrase(etiqueta));
        izquierda.setPadding(8);
        izquierda.setBackgroundColor(new Color(241, 244, 247));
        PdfPCell derecha = new PdfPCell(new Phrase(valor == null ? "—" : valor));
        derecha.setPadding(8);
        tabla.addCell(izquierda);
        tabla.addCell(derecha);
    }
}
