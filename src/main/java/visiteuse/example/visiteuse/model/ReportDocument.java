package visiteuse.example.visiteuse.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "reports")
public class ReportDocument {

    @Id
    private String id;

    private String sessionId;
    private byte[] pdfData;
    private LocalDateTime createdAt;

    public ReportDocument(String sessionId, byte[] pdfData) {
        this.sessionId = sessionId;
        this.pdfData = pdfData;
        this.createdAt = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getSessionId() { return sessionId; }
    public byte[] getPdfData() { return pdfData; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}