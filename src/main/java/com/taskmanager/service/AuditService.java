package com.taskmanager.service;

import com.taskmanager.model.AuditLog;
import com.taskmanager.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;

@Service
public class AuditService {
    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    public void log(UUID userId, String username, String action, UUID taskId) {
        repository.save(new AuditLog(userId, username, action, taskId));
    }

    public List<AuditLog> getLogsByTaskId(UUID taskId) {
        return repository.findByTaskIdOrderByTimestampDesc(taskId);
    }
}
