package com.zosh.response;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ReviewItemDTO {

    private Long id;
    private Long userId;
    private String userName;
    private String reviewText;
    private LocalDateTime createdAt;
}
