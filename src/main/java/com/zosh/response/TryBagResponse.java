package com.zosh.response;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TryBagResponse {

    private Long tryBagId;
    private List<TryBagItemResponse> items;
    private Integer totalItems;
}