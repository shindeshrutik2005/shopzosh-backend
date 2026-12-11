package com.zosh.model;

import java.time.LocalDateTime;

import com.zosh.enums.TrialStatus;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "trial_status_history")
public class TrialStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "trial_booking_id", nullable = false)
    private TrialBooking trialBooking;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TrialStatus status;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    private String notes;

    @PrePersist
    protected void onCreate() {
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
    }
}