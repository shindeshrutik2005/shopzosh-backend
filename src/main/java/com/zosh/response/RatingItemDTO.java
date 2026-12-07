package com.zosh.response;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class RatingItemDTO {

    private Long id;
    private Long userId;
    private String userName;
    private Double rating;
    private LocalDateTime createdAt;
}
