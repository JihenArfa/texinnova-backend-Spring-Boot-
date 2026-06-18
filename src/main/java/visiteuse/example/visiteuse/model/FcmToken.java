package visiteuse.example.visiteuse.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "fcm_tokens")
public class FcmToken {

    @Id
    private String id;
    private String token;
    private String email;

    public FcmToken() {}

    public FcmToken(String token, String email) {
        this.token = token;
        this.email = email;
    }

    public String getId() { return id; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}