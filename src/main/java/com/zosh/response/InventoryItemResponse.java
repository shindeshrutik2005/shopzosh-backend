package com.zosh.response;

import java.util.List;

import com.zosh.model.Product;
import com.zosh.model.Size;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class InventoryItemResponse {

    private Long productId;
    private String title;
    private String brand;
    private String color;
    private Integer quantity;
    private List<SizeInfo> sizes;
    private Boolean lowStock;
    private CategoryInfo category;
    private String imageUrl;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SizeInfo {
        private String name;
        private Integer quantity;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class CategoryInfo {
        private Long id;
        private String name;
        private Long parentId;
        private String parentName;
        private Integer level;
    }

    public InventoryItemResponse(Product product) {
        this.productId = product.getId();
        this.title = product.getTitle();
        this.brand = product.getBrand();
        this.color = product.getColor();
        this.quantity = product.getQuantity();
        this.sizes = (product.getSize() != null)
                ? product.getSize().stream()
                    .map(s -> new SizeInfo(s.getName(), s.getQuantity()))
                    .collect(java.util.stream.Collectors.toList())
                : List.of();
        this.lowStock = isLowStock(product);
        this.category = buildCategoryInfo(product.getCategory());
        this.imageUrl = product.getImageUrl();
    }

    private CategoryInfo buildCategoryInfo(com.zosh.model.Category category) {
        if (category == null) return null;
        CategoryInfo info = new CategoryInfo();
        info.setId(category.getId());
        info.setName(category.getName());
        info.setLevel(category.getLevel());
        if (category.getParentCategory() != null) {
            info.setParentId(category.getParentCategory().getId());
            info.setParentName(category.getParentCategory().getName());
        }
        return info;
    }

    private boolean isLowStock(Product product) {
        if (product.getQuantity() != null && product.getQuantity() <= 0) {
            return true;
        }
        if (product.getSize() != null && !product.getSize().isEmpty()) {
            return product.getSize().stream().allMatch(s -> s.getQuantity() <= 0);
        }
        return false;
    }
}
