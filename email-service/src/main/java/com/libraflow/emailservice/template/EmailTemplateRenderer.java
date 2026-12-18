package com.libraflow.emailservice.template;

import com.libraflow.emailservice.messaging.EmailMessage;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class EmailTemplateRenderer {
    public String render(EmailMessage message) {
        boolean borrowed = "BookBorrowed".equals(message.eventType());
        boolean returned = "BookReturned".equals(message.eventType());
        String badge = borrowed ? "Checked out" : returned ? "Returned" : "Library update";
        String title = borrowed ? "Your book is checked out"
                : returned ? "Your book has been returned" : message.subject();
        String description = borrowed
                ? "Your library checkout is confirmed. Happy reading!"
                : returned ? "Your return is confirmed. Thank you for using LibraFlow."
                : message.body();

        String details = detailRow("Book reference", message.bookId())
                + detailRow("Borrowing reference", message.borrowingId());
        String detailSection = details.isEmpty() ? "" : """
                <tr><td style="padding:0 32px 28px">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="border:1px solid #e2e8f0;border-radius:12px;background:#f8fafc">
                    <tr><td style="padding:18px 18px 8px;font-size:12px;font-weight:700;letter-spacing:1px;color:#475569">DETAILS</td></tr>
                    %s
                  </table>
                </td></tr>
                """.formatted(details);

        return """
                <!doctype html>
                <html lang="en">
                <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"></head>
                <body style="margin:0;padding:0;background:#eef2ff;font-family:Arial,Helvetica,sans-serif;color:#0f172a">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#eef2ff">
                    <tr><td align="center" style="padding:32px 12px">
                      <table role="presentation" width="600" cellpadding="0" cellspacing="0" style="width:100%%;max-width:600px;background:#ffffff;border:1px solid #dbe3f4;border-radius:18px;overflow:hidden">
                        <tr><td style="padding:22px 32px;background:#312e81;color:#ffffff">
                          <table role="presentation" cellpadding="0" cellspacing="0"><tr>
                            <td style="width:38px;height:38px;text-align:center;background:#6366f1;border-radius:9px;font-size:23px;font-weight:700">L</td>
                            <td style="padding-left:12px;font-size:23px;font-weight:700;letter-spacing:-0.7px">LibraFlow</td>
                          </tr></table>
                        </td></tr>
                        <tr><td style="padding:32px 32px 24px">
                          <span style="display:inline-block;padding:6px 12px;border-radius:20px;background:#e0e7ff;color:#3730a3;font-size:12px;font-weight:700">%s</span>
                          <h1 style="margin:18px 0 10px;font-size:28px;line-height:1.25;letter-spacing:-0.7px;color:#0f172a">%s</h1>
                          <p style="margin:0;font-size:16px;line-height:1.6;color:#475569">%s</p>
                        </td></tr>
                        %s
                        <tr><td style="padding:20px 32px;border-top:1px solid #e2e8f0;color:#64748b;font-size:12px;line-height:1.6">
                          LibraFlow Library<br>This is an automated message about your library activity.
                        </td></tr>
                      </table>
                    </td></tr>
                  </table>
                </body>
                </html>
                """.formatted(escape(badge), escape(title), escape(description).replace("\n", "<br>"), detailSection);
    }

    private String detailRow(String label, UUID value) {
        if (value == null) return "";
        return """
                <tr><td style="padding:8px 18px 16px">
                  <div style="font-size:13px;color:#475569">%s</div>
                  <div style="padding-top:4px;font-family:Consolas,monospace;font-size:13px;color:#0f172a;word-break:break-all">%s</div>
                </td></tr>
                """.formatted(escape(label), escape(value.toString()));
    }

    private String escape(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
