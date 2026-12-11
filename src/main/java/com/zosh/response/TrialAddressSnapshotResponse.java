package com.zosh.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialAddressSnapshotResponse {

    private String fullName;
    private String email;
    private String mobile;
    private String streetAddress;
    private String city;
    private String state;
    private String zipCode;
    private String landmark;
    private String deliveryInstructions;
}