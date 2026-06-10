package comtax.gov.webapp.service;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import comtax.gov.webapp.model.TransferOrder;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;

@Service
public class TransferPdfService {

	public byte[] generateTransferPdf(TransferOrder order) {

		try {

			ByteArrayOutputStream baos = new ByteArrayOutputStream();

			PdfWriter writer = new PdfWriter(baos);

			PdfDocument pdf = new PdfDocument(writer);

			Document document = new Document(pdf);

			/* TITLE */
			Paragraph title = new Paragraph("TRANSFER ORDER").setBold().setFontSize(22)
					.setTextAlignment(TextAlignment.CENTER).setFontColor(ColorConstants.BLUE);

			document.add(title);

			document.add(new Paragraph("\n"));

			/* TABLE */
			Table table = new Table(UnitValue.createPercentArray(new float[] { 35, 65 }));

			table.setWidth(UnitValue.createPercentValue(100));

			addRow(table, "Transfer Order ID", order.getTransferOrderId());

			addRow(table, "Employee HRMS Code", order.getEmployeeHrmsCode());

			addRow(table, "Employee Name", order.getEmployeeName());

			addRow(table, "From Office", order.getFromOfficeName());

			addRow(table, "To Office", order.getToOfficeName());

			addRow(table, "Transfer Date", String.valueOf(order.getTransferDate()));

			addRow(table, "Relieving Date", String.valueOf(order.getRelievingDate()));

			addRow(table, "Joining Date", String.valueOf(order.getJoiningDate()));

			addRow(table, "Status", order.getStatus());

			addRow(table, "Remarks", order.getRemarks());

			document.add(table);

			document.add(new Paragraph("\n\n"));

			document.add(new Paragraph("Authorized Signatory").setBold().setTextAlignment(TextAlignment.RIGHT));

			document.close();

			return baos.toByteArray();

		} catch (Exception e) {

			throw new RuntimeException("PDF generation failed", e);
		}
	}

	private void addRow(Table table, String key, String value) {

		table.addCell(new Cell().add(new Paragraph(key).setBold()));

		table.addCell(new Cell().add(new Paragraph(value != null ? value : "-")));
	}
}
