package com.zosh.response;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.zosh.enums.TrialStatus;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialNotificationResponse {

    private Long id;
    private String trialId;
    private String customerName;
    private TrialStatus trialStatus;
    private String paymentStatus;
    private LocalDateTime bookingDate;
    private Boolean isRead;
}