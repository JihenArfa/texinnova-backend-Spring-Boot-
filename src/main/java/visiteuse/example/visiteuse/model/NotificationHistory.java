package visiteuse.example.visiteuse.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;
import java.util.Map;

@Document(collection = "notification_history")
public class NotificationHistory {

    @Id
    private String id;
    private String type;
    private String title;
    private String message;
    private String time;
    private boolean read;
    private Map<String, String> data;
    private String imageBase64;      // ← NOUVEAU : stocke l'image
    private String imageMimeType;    // ← NOUVEAU : "image/jpeg" etc.
    private LocalDateTime createdAt;

    public NotificationHistory() {}

    public NotificationHistory(String type, String title, String message,
                               String time, Map<String, String> data) {
        this.type      = type;
        this.title     = title;
        this.message   = message;
        this.time      = time;
        this.read      = false;
        this.data      = data;
        this.createdAt = LocalDateTime.now();
    }

    // ── Getters / Setters ──────────────────────────────────
    public String getId()                    { return id; }
    public void setId(String id)             { this.id = id; }
    public String getType()                  { return type; }
    public void setType(String type)         { this.type = type; }
    public String getTitle()                 { return title; }
    public void setTitle(String title)       { this.title = title; }
    public String getMessage()               { return message; }
    public void setMessage(String message)   { this.message = message; }
    public String getTime()                  { return time; }
    public void setTime(String time)         { this.time = time; }
    public boolean isRead()                  { return read; }
    public void setRead(boolean read)        { this.read = read; }
    public Map<String, String> getData()     { return data; }
    public void setData(Map<String, String> data) { this.data = data; }
    public String getImageBase64()           { return imageBase64; }
    public void setImageBase64(String imageBase64) { this.imageBase64 = imageBase64; }
    public String getImageMimeType()         { return imageMimeType; }
    public void setImageMimeType(String imageMimeType) { this.imageMimeType = imageMimeType; }
    public LocalDateTime getCreatedAt()      { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}