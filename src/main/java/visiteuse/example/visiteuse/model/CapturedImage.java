package visiteuse.example.visiteuse.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;

@Document(collection = "captured_images")
public class CapturedImage {

    @Id
    private String id;

    private String sessionId;
    private String imageBase64;
    private String imageMimeType;
    private LocalDateTime capturedAt;
    private boolean used;

    // "CAMERA" = Raspberry Pi automatique | "MANUAL" = upload manuel utilisateur
    private String source = "CAMERA";

    // Soft delete
    private boolean deleted = false;
    private LocalDateTime deletedAt;

    public String getId()                              { return id; }
    public void   setId(String id)                    { this.id = id; }

    public String getSessionId()                       { return sessionId; }
    public void   setSessionId(String s)               { this.sessionId = s; }

    public String getImageBase64()                     { return imageBase64; }
    public void   setImageBase64(String s)             { this.imageBase64 = s; }

    public String getImageMimeType()                   { return imageMimeType; }
    public void   setImageMimeType(String s)           { this.imageMimeType = s; }

    public LocalDateTime getCapturedAt()               { return capturedAt; }
    public void          setCapturedAt(LocalDateTime d){ this.capturedAt = d; }

    public boolean isUsed()                            { return used; }
    public void    setUsed(boolean used)               { this.used = used; }

    public String getSource()                          { return source; }
    public void   setSource(String source)             { this.source = source; }

    public boolean isDeleted()                         { return deleted; }
    public void    setDeleted(boolean deleted)         { this.deleted = deleted; }

    public LocalDateTime getDeletedAt()                { return deletedAt; }
    public void          setDeletedAt(LocalDateTime d) { this.deletedAt = d; }
}