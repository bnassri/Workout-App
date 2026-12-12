package com.example.workoutlogger.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "workout_session")
public class WorkoutSession {

    /* ===============================
       Relationships
       =============================== */

    @OneToMany(
            mappedBy = "session",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<WorkoutSet> sets = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private WorkoutTemplate template;

    /* ===============================
       Columns
       =============================== */

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false, length = 36)
    private UUID id;

    @Column(nullable = false)
    private Instant startTime;

    private Instant endTime;

    @Column(nullable = false)
    private String status;

    @Column(columnDefinition = "TEXT")
    private String notes;
    private Long activeMillis;   // banked time from finished segments
    private Instant resumedAt;   // start of current running segment; null when paused/ended

    /* ===============================
       Constructors
       =============================== */

    public WorkoutSession() {
        // JPA only
    }

    public WorkoutSession(UUID id, Instant startTime, String status) {
        this.id = id;
        this.startTime = startTime;
        this.status = status;
        this.activeMillis = 0L;
        this.resumedAt = startTime;
    }

    /* ===============================
       Domain behavior
       =============================== */

    public void pause(Instant now) {
        if (resumedAt == null) return;
        bank(now);
        this.status = "PAUSED";
    }

    public void resume(Instant now) {
        if (resumedAt != null || endTime != null) return;
        this.resumedAt = now;
        this.status = "IN_PROGRESS";
    }

    public void end(Instant endTime) {
        if (resumedAt != null) bank(endTime);
        this.endTime = endTime;
        this.status = "COMPLETED";
    }

    private void bank(Instant now) {
        activeMillis += java.time.Duration.between(resumedAt, now).toMillis();
        resumedAt = null;
    }

    public long getActiveMillis(Instant now) {
        if (activeMillis == null) {   // sessions created before this feature
            Instant until = endTime != null ? endTime : now;
            return java.time.Duration.between(startTime, until).toMillis();
        }
        long total = activeMillis;
        if (resumedAt != null) total += java.time.Duration.between(resumedAt, now).toMillis();
        return total;
    }

    /* ===============================
       Getters / Setters
       =============================== */

    public UUID getId() {
        return id;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public String getStatus() {
        return status;
    }

    public List<WorkoutSet> getSets() {
        return sets;
    }

    public WorkoutTemplate getTemplate() {
        return template;
    }

    public void setTemplate(WorkoutTemplate template) {
        this.template = template;
    }

    public Instant getResumedAt() {
        return resumedAt;
    }

    public Long getBankedMillis() {
        return activeMillis;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}