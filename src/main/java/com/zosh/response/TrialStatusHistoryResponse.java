package com.zosh.response;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.zosh.enums.TrialStatus;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialStatusHistoryResponse {

    private Long id;
    private TrialStatus status;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private String notes;
}