package com.zosh.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialSummaryResponse {

    private Long newRequests;
    private Long ongoingTrials;
    private Long completedTrials;
}