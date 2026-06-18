package visiteuse.example.visiteuse.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendCode(String to, String code) {
        try {
            System.out.println("[EmailService] Préparation de l'envoi du code à " + to);
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject("Code de réinitialisation du mot de passe");
            message.setText("Votre code pour réinitialiser le mot de passe est : " + code);
            mailSender.send(message);
            System.out.println("[EmailService] Code envoyé avec succès : " + code + " à " + to);
        } catch (Exception e) {
            System.out.println("[EmailService] ERREUR envoi email : " + e.getMessage());
            throw new RuntimeException("Impossible d'envoyer le mail : " + e.getMessage());
        }
    }
}
