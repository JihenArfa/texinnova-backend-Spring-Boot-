package visiteuse.example.visiteuse.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import visiteuse.example.visiteuse.dto.SessionMachineDto;
import visiteuse.example.visiteuse.model.SessionMachine;
import visiteuse.example.visiteuse.service.SessionMachineService;
import visiteuse.example.visiteuse.repository.DefectRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth/sessions")
public class SessionMachineController {

    private final SessionMachineService service;
    private final DefectRepository defectRepository;

    public SessionMachineController(SessionMachineService service,
                                    DefectRepository defectRepository) {
        this.service = service;
        this.defectRepository = defectRepository;
    }

    @PostMapping("/start")
    public ResponseEntity<SessionMachineDto> startSession(
            @RequestBody SessionMachineDto request) {
        // ✅ Nettoyer vieilles sessions avant d'en créer une nouvelle
        service.nettoyerVieilleSessions();
        SessionMachine session = service.demarrerSession(request.toModel());
        return ResponseEntity.ok(SessionMachineDto.fromModel(session));
    }

    @PostMapping("/stop/{id}")
    public ResponseEntity<SessionMachineDto> stopSession(@PathVariable String id) {
        SessionMachine stopped = service.arreterSession(id);
        return ResponseEntity.ok(SessionMachineDto.fromModel(stopped));
    }

    @GetMapping("/all")
    public ResponseEntity<List<SessionMachineDto>> getAllSessions() {
        return ResponseEntity.ok(service.getAllSessions().stream()
                .map(SessionMachineDto::fromModel)
                .collect(Collectors.toList()));
    }

    @GetMapping("/active")
    public ResponseEntity<SessionMachineDto> getActiveSession() {
        try {
            // ✅ Nettoyer vieilles sessions d'abord
            service.nettoyerVieilleSessions();
            SessionMachine session = service.getActiveSession();
            if (session == null) return ResponseEntity.noContent().build();
            return ResponseEntity.ok(SessionMachineDto.fromModel(session));
        } catch (Exception e) {
            return ResponseEntity.noContent().build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<SessionMachineDto> getSessionById(@PathVariable String id) {
        try {
            SessionMachine session = service.getSessionById(id);
            if (session == null) return ResponseEntity.notFound().build();
            return ResponseEntity.ok(SessionMachineDto.fromModel(session));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalSessions", service.countAllSessions());
        stats.put("archivedSessions", service.countArchivedSessions());
        stats.put("totalDefects", defectRepository.count());
        return ResponseEntity.ok(stats);
    }

    @PostMapping("/restore/{id}")
    public ResponseEntity<SessionMachineDto> restoreSession(@PathVariable String id) {
        return ResponseEntity.ok(
                SessionMachineDto.fromModel(service.restoreSession(id)));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<SessionMachineDto> deleteSession(@PathVariable String id) {
        return ResponseEntity.ok(
                SessionMachineDto.fromModel(service.archiveSession(id)));
    }

    @GetMapping("/archived")
    public ResponseEntity<List<SessionMachineDto>> getArchivedSessions() {
        return ResponseEntity.ok(service.getAllArchivedSessions().stream()
                .map(SessionMachineDto::fromModel).toList());
    }
}