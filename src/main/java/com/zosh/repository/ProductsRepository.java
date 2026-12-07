
package com.zosh.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.zosh.model.Product;

@Repository
public interface ProductsRepository extends JpaRepository<Product, Long> {

    @Query("SELECT COUNT(p) FROM Product p WHERE p.category.id = :categoryId")
    Long countByCategoryId(@Param("categoryId") Long categoryId);

    @Query("SELECT p FROM Product p " +
           "LEFT JOIN p.category c " +
           "WHERE (:category IS NULL OR :category = '' OR LOWER(c.name) = LOWER(:category)) " +
           "AND (:minPrice IS NULL OR p.discountedPrice >= :minPrice) " +
           "AND (:maxPrice IS NULL OR p.discountedPrice <= :maxPrice) " +
           "AND (:minDiscount IS NULL OR p.discountPersent >= :minDiscount) " +
           "ORDER BY " +
           "CASE WHEN :sort = 'price_low' THEN p.discountedPrice END ASC, " +
           "CASE WHEN :sort = 'price_high' THEN p.discountedPrice END DESC")
    List<Product> filterProducts(
            @Param("category") String category,
            @Param("minPrice") Integer minPrice,
            @Param("maxPrice") Integer maxPrice,
            @Param("minDiscount") Integer minDiscount,
            @Param("sort") String sort
    );

    @Query("SELECT p FROM Product p " +
           "LEFT JOIN p.category c " +
           "LEFT JOIN c.parentCategory c2 " +
           "LEFT JOIN c2.parentCategory c1 " +
           "WHERE (:hasCategories = false OR LOWER(c.name) IN :categories) " +
           "AND (:topCategory IS NULL OR :topCategory = '' " +
           "     OR LOWER(c1.name) = LOWER(:topCategory) " +
           "     OR LOWER(c2.name) = LOWER(:topCategory) " +
           "     OR LOWER(c.name) = LOWER(:topCategory)) " +
           "AND (:minPrice IS NULL OR p.discountedPrice >= :minPrice) " +
           "AND (:maxPrice IS NULL OR p.discountedPrice <= :maxPrice) " +
           "AND (:minDiscount IS NULL OR p.discountPersent >= :minDiscount) " +
           "ORDER BY " +
           "CASE WHEN :sort = 'price_low' THEN p.discountedPrice END ASC, " +
           "CASE WHEN :sort = 'price_high' THEN p.discountedPrice END DESC")
    List<Product> filterProductsWithHierarchy(
            @Param("hasCategories") boolean hasCategories,
            @Param("categories") List<String> categories,
            @Param("topCategory") String topCategory,
            @Param("minPrice") Integer minPrice,
            @Param("maxPrice") Integer maxPrice,
            @Param("minDiscount") Integer minDiscount,
            @Param("sort") String sort
    );

    @Query("SELECT DISTINCT p.title FROM Product p " +
           "WHERE LOWER(p.title) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "ORDER BY p.title ASC")
    List<String> findProductTitlesByQuery(@Param("query") String query);

    @Query("SELECT DISTINCT p.brand FROM Product p " +
           "WHERE LOWER(p.brand) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "ORDER BY p.brand ASC")
    List<String> findBrandsByQuery(@Param("query") String query);

    @Query("SELECT DISTINCT c.name FROM Product p " +
           "LEFT JOIN p.category c " +
           "WHERE LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "ORDER BY c.name ASC")
    List<String> findCategoriesByQuery(@Param("query") String query);

    @Query("SELECT p FROM Product p " +
            "LEFT JOIN p.category c " +
            "LEFT JOIN c.parentCategory c2 " +
            "LEFT JOIN c2.parentCategory c1 " +
            "WHERE (LOWER(p.title) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "   OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "   OR LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "   OR LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "   OR LOWER(c1.name) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "   OR LOWER(c2.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
            "ORDER BY " +
            "CASE WHEN :sort = 'price_low' THEN p.discountedPrice END ASC, " +
            "CASE WHEN :sort = 'price_high' THEN p.discountedPrice END DESC")
    List<Product> searchProducts(@Param("query") String query, @Param("sort") String sort);

    @Query("SELECT p FROM Product p " +
            "LEFT JOIN p.category c " +
            "LEFT JOIN c.parentCategory c2 " +
            "LEFT JOIN c2.parentCategory c1 " +
            "WHERE (:gender IS NULL OR LOWER(c1.name) = LOWER(:gender)) " +
            "AND (:hasCategories = false OR LOWER(c.name) IN :categories " +
            "     OR LOWER(c2.name) IN :categories " +
            "     OR LOWER(c1.name) IN :categories) " +
            "AND (:hasColors = false OR LOWER(p.color) IN :colors) " +
            "AND (:hasBrands = false OR LOWER(p.brand) IN :brands) " +
            "AND (:keywords IS NULL OR :keywords = '' OR " +
            "     LOWER(p.title) LIKE LOWER(CONCAT('%', :keywords, '%')) " +
            "     OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keywords, '%')) " +
            "     OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :keywords, '%'))) " +
            "ORDER BY " +
            "CASE WHEN :sort = 'price_low' THEN p.discountedPrice END ASC, " +
            "CASE WHEN :sort = 'price_high' THEN p.discountedPrice END DESC")
    List<Product> searchProductsByCriteria(
            @Param("gender") String gender,
            @Param("hasCategories") boolean hasCategories,
            @Param("categories") List<String> categories,
            @Param("hasColors") boolean hasColors,
            @Param("colors") List<String> colors,
            @Param("hasBrands") boolean hasBrands,
            @Param("brands") List<String> brands,
            @Param("keywords") String keywords,
            @Param("sort") String sort);
}
