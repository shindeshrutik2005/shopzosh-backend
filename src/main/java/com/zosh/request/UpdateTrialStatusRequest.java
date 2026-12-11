package com.zosh.request;

import com.zosh.enums.TrialStatus;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateTrialStatusRequest {

    @NotNull(message = "Status is required")
    private TrialStatus status;

    private String notes;
}