package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.entity.AuditAction;
import com.ilgarscode.edurank.entity.AuditLog;
import com.ilgarscode.edurank.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository repository;

    public AuditLogService(
            AuditLogRepository repository
    ) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getAllLogs() {
        return repository.findAllByOrderByIdDesc();
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getLogsByStudent(
            String studentId
    ) {
        return repository.findByStudentIdOrderByIdDesc(studentId);
    }

    public void log(
            String studentId,
            AuditAction action
    ) {

        AuditLog auditLog = new AuditLog();

        auditLog.setStudentId(studentId);
        auditLog.setAction(action.name());
        auditLog.setCreatedAt(LocalDateTime.now());

        repository.save(auditLog);
    }
}
