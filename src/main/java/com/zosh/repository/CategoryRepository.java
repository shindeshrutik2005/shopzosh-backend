
package com.zosh.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.zosh.model.Category;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    Category findByName(String name);

    Category findFirstByNameIgnoreCaseAndParentCategoryIsNull(String name);

    Category findFirstByNameIgnoreCaseAndParentCategoryId(String name, Long parentCategoryId);

    @Query("SELECT c FROM Category c WHERE c.name = :name AND c.parentCategory.name = :parentCategoryName")
    Category findByNameAndParant(
            @Param("name") String name,
            @Param("parentCategoryName") String parentCategoryName
    );
}
