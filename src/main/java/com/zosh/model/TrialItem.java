package com.zosh.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "trial_items")
public class TrialItem {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "trial_booking_id", nullable = false)
    private TrialBooking trialBooking;

    @ManyToOne
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private String size;

    private String color;

    @Column(name = "product_name")
    private String productName;

    @Column(name = "product_brand")
    private String productBrand;

    @Column(name = "product_image_url")
    private String productImageUrl;

    @Column(name = "discounted_price")
    private Integer discountedPrice;

    @Column(name = "is_purchased")
    private Boolean isPurchased = false;

    @Column(name = "is_returned")
    private Boolean isReturned = false;

    @Column(name = "returned_at")
    private java.time.LocalDateTime returnedAt;

    @Column(name = "return_condition")
    private String returnCondition;

    @Column(name = "stock_reserved")
    private Boolean stockReserved = false;
}