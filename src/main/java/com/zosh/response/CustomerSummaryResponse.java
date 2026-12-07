package com.zosh.response;

import java.time.LocalDateTime;
import java.util.List;

import com.zosh.model.Order;
import com.zosh.model.User;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CustomerSummaryResponse {

    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String mobile;
    private String role;
    private LocalDateTime createdAt;
    private Integer orderCount;
    private Double totalSpent;

    public CustomerSummaryResponse(User user, Integer orderCount, Double totalSpent) {
        this.id = user.getId();
        this.firstName = user.getFirstName();
        this.lastName = user.getLastName();
        this.email = user.getEmail();
        this.mobile = user.getMobile();
        this.role = user.getRole() != null ? user.getRole().name() : null;
        this.createdAt = user.getCreatedAt();
        this.orderCount = orderCount;
        this.totalSpent = totalSpent;
    }
}
