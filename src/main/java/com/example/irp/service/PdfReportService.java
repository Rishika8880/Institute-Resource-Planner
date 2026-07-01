package com.example.irp.service;

import com.example.irp.entity.Allocation;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;
import java.awt.Color;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfReportService {

    public void generateAllocationReport(List<Allocation> allocations, HttpServletResponse response) throws IOException {
        Document document = new Document(PageSize.A4.rotate()); // Landscape mode for more space
        PdfWriter.getInstance(document, response.getOutputStream());

        document.open();

        // 1. Font Setup
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.BLACK);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
        Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);

        // 2. Report Header Title
        Paragraph title = new Paragraph("Institute RP - Allocation Reports History", titleFont);
        title.setAlignment(Paragraph.ALIGN_CENTER);
        title.setSpacingAfter(20);
        document.add(title);

        // 3. Table Setup (Columns match your admin dashboard)
        PdfPTable table = new PdfPTable(7); // 7 columns
        table.setWidthPercentage(100);
        table.setWidths(new float[] {2.5f, 1.2f, 2.5f, 0.8f, 4.5f, 1.5f, 1.2f}); // Column spacing ratios

        // 4. Define Table Headers
        String[] headers = {"User Name", "Res ID", "Resource Name", "Qty", "Date & Time Range", "Status", "Fine"};
        for (String headerText : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(headerText, headerFont));
            cell.setBackgroundColor(new Color(15, 23, 42)); // Match your sidebar background color (#0f172a)
            cell.setPadding(8);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(cell);
        }

        // Date formatter matching your UI design
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm");

        // 5. Populate Data Rows with Null-Safe Checks
        for (Allocation alloc : allocations) {

            // Safe User Name Extraction
            String userName = (alloc.getUser() != null) ? alloc.getUser().getUserName() : "Unknown User";
            table.addCell(new PdfPCell(new Phrase(userName, bodyFont)));

            // Safe Resource ID Extraction
            table.addCell(new PdfPCell(new Phrase(String.valueOf(alloc.getResourceId()), bodyFont)));

            // Safe Resource Name Extraction
            String resName = (alloc.getResource() != null) ? alloc.getResource().getResource_name() : "N/A";
            table.addCell(new PdfPCell(new Phrase(resName, bodyFont)));

            // Quantity
            table.addCell(new PdfPCell(new Phrase(String.valueOf(alloc.getQuantity()), bodyFont)));

            // Date Range Text Formatting
            String startTimeStr = alloc.getStartTime() != null ? alloc.getStartTime().format(formatter) : "N/A";
            String endTimeStr = alloc.getEndTime() != null ? alloc.getEndTime().format(formatter) : "N/A";
            String dateRange = startTimeStr + " -> " + endTimeStr;
            table.addCell(new PdfPCell(new Phrase(dateRange, bodyFont)));

            // Status
            String statusText = (alloc.getStatus() != null) ? alloc.getStatus() : "PENDING";
            table.addCell(new PdfPCell(new Phrase(statusText, bodyFont)));

            // Fine Amount
            String fineStr = (alloc.getFineAmount() != null && alloc.getFineAmount() > 0) ? "Rs." + alloc.getFineAmount() : "Rs.0.0";
            table.addCell(new PdfPCell(new Phrase(fineStr, bodyFont)));
        }

        // 6. Write and Close
        document.add(table);
        document.close();
    }
}