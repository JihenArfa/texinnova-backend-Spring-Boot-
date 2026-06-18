package visiteuse.example.visiteuse.service;

import org.springframework.stereotype.Service;
import visiteuse.example.visiteuse.model.SessionMachine;
import visiteuse.example.visiteuse.repository.SessionMachineRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SessionMachineService {

    private final SessionMachineRepository repository;

    public SessionMachineService(SessionMachineRepository repository) {
        this.repository = repository;
    }

    public SessionMachine demarrerSession(SessionMachine session) {
        SessionMachine newSession = new SessionMachine();
        newSession.setFournisseur(session.getFournisseur());
        newSession.setTypeTissu(session.getTypeTissu());
        newSession.setCouleur(session.getCouleur());
        newSession.setLargeur(session.getLargeur());
        newSession.setRemarque(session.getRemarque());
        newSession.setReferenceTissu(session.getReferenceTissu());
        newSession.setDateDebut(LocalDateTime.now());
        newSession.setDateFin(null);
        newSession.setArchived(false);
        return repository.save(newSession);
    }

    public SessionMachine arreterSession(String sessionId) {
        SessionMachine session = repository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Session non trouvée"));
        session.setDateFin(LocalDateTime.now());
        return repository.save(session);
    }

    public List<SessionMachine> getAllSessions() {
        return repository.findAll().stream()
                .filter(s -> !s.isArchived()).toList();
    }

    public List<SessionMachine> getAllArchivedSessions() {
        return repository.findAll().stream()
                .filter(SessionMachine::isArchived).toList();
    }

    public SessionMachine archiveSession(String id) {
        SessionMachine session = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Session non trouvée"));
        session.setArchived(true);
        return repository.save(session);
    }

    public SessionMachine restoreSession(String id) {
        SessionMachine session = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Session non trouvée"));
        session.setArchived(false);
        return repository.save(session);
    }

    public SessionMachine getSessionById(String id) {
        return repository.findById(id).orElse(null);
    }

    // ✅ Seulement sessions des dernières 24h
    public SessionMachine getActiveSession() {
        LocalDateTime hier = LocalDateTime.now().minusHours(24);
        return repository
                .findTopByDateFinIsNullAndArchivedFalseAndDateDebutAfterOrderByDateDebutDesc(hier);
    }

    // ✅ Nettoyer les vieilles sessions jamais arrêtées
    public void nettoyerVieilleSessions() {
        LocalDateTime hier = LocalDateTime.now().minusHours(24);
        List<SessionMachine> vieilles = repository
                .findByDateFinIsNullAndArchivedFalseAndDateDebutBefore(hier);
        for (SessionMachine s : vieilles) {
            s.setDateFin(hier);
            s.setArchived(true);
        }
        if (!vieilles.isEmpty()) repository.saveAll(vieilles);
    }

    public long countAllSessions() { return repository.count(); }
    public long countArchivedSessions() { return repository.countByArchivedTrue(); }
    public long countActiveSessions() { return repository.countByArchivedFalse(); }
}