package com.zjgsu.gjh.menu_service.repository;

import com.zjgsu.gjh.menu_service.model.Cuisine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// 菜品仓库
@Repository
public interface CuisineRepository extends JpaRepository<Cuisine, String> {
    Optional<Cuisine> findByCode(String code);

    @Query("SELECT c FROM Cuisine c WHERE c.title LIKE %:keyword%")
    List<Cuisine> findByTitleContaining(@Param("keyword") String keyword);

    @Query("SELECT c FROM Cuisine c WHERE c.enrolled < c.capacity")
    List<Cuisine> findAvailableCuisines();

    boolean existsByCode(String code);

    @Query("SELECT COUNT(c) > 0 FROM Cuisine c WHERE c.code = :code AND c.id != :id")
    boolean existsByCodeAndIdNot(@Param("code") String code, @Param("id") String id);
}
