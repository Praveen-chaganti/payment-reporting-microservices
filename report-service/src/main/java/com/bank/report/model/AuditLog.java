package com.bank.report.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "audit_log")
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String eventType;
    private String actor;
    private String entityType;
    private String entityId;

    @Column(name = "old_value_json", columnDefinition = "TEXT")
    private String previousValueJson;

    @Column(name = "new_value_json", columnDefinition = "TEXT")
    private String currentValueJson;

    @Column(name = "created_at")
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getActor() { return actor; }
    public void setActor(String actor) { this.actor = actor; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public String getPreviousValueJson() { return previousValueJson; }
    public void setPreviousValueJson(String previousValueJson) { this.previousValueJson = previousValueJson; }
    public String getCurrentValueJson() { return currentValueJson; }
    public void setCurrentValueJson(String currentValueJson) { this.currentValueJson = currentValueJson; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
