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
    private Long trialCount;
    private List<MonthlySale> monthlySales;
    private List<Order> recentOrders;
    private List<Product> recentProducts;
    private List<Product> lowStockProducts;

    // Time-period specific fields
    private String timePeriod;
    private Double periodTotalSales;
    private Long periodTotalOrders;
    private Long periodDeliveredOrders;
    private List<ChartDataPoint> salesChartData;
    private List<ChartDataPoint> orderHistoryChartData;
    private List<OrderStatusCount> orderStatusChartData;
    private List<RecentOrderResponse> recentOrdersDetailed;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MonthlySale {
        private String month;
        private Double sales;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChartDataPoint {
        private String label;
        private Double value;
        private String date;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class OrderStatusCount {
        private String status;
        private Long count;
        private String color;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RecentOrderResponse {
        private Long id;
        private String orderId;
        private String productName;
        private String customerName;
        private LocalDateTime orderDate;
        private String orderStatus;
        private Integer totalAmount;
    }
}