package com.zosh.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Embeddable
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialAddressSnapshot {

    @Column(name = "trial_full_name")
    private String fullName;

    @Column(name = "trial_email")
    private String email;

    @Column(name = "trial_mobile")
    private String mobile;

    @Column(name = "trial_street_address")
    private String streetAddress;

    @Column(name = "trial_city")
    private String city;

    @Column(name = "trial_state")
    private String state;

    @Column(name = "trial_zip_code")
    private String zipCode;

    @Column(name = "trial_landmark")
    private String landmark;

    @Column(name = "trial_delivery_instructions")
    private String deliveryInstructions;
}