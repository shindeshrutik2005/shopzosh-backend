package com.zosh.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.zosh.model.Order;
import com.zosh.model.Product;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DashboardStatsResponse {

    private Long totalOrders;
    private Double totalSales;
    private Long totalCustomers;
    private Long totalProducts;
    private List<MonthlySale> monthlySales;
    private List<Order> recentOrders;
    private List<Product> recentProducts;
    private List<Product> lowStockProducts;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MonthlySale {
        private String month;
        private Double sales;
    }
}
