package tspw.aasm.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Image;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;

/** Dibuja la hoja membretada como fondo en cada página del documento PDF. */
public class MembretePdfEvent extends PdfPageEventHelper {

    private final byte[] imagenMembrete;

    public MembretePdfEvent(byte[] imagenMembrete) {
        this.imagenMembrete = imagenMembrete;
    }

    @Override
    public void onEndPage(PdfWriter writer, Document document) {
        try {
            Image fondo = Image.getInstance(imagenMembrete);
            fondo.scaleAbsolute(document.getPageSize().getWidth(), document.getPageSize().getHeight());
            fondo.setAbsolutePosition(0, 0);
            writer.getDirectContentUnder().addImage(fondo);
        } catch (Exception e) {
            throw new IllegalStateException("No fue posible colocar la hoja membretada en el PDF.", e);
        }
    }
}
