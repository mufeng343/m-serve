package com.zjgsu.gjh.order_service.repository;

import com.zjgsu.gjh.order_service.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {

    List<Order> findByCuisineId(String cuisineId);
    List<Order> findByStudentId(String studentId);
    List<Order> findByStatus(Order.OrderStatus status);

    // 修改：使用 cuisine_id 字段查询
    @Query("SELECT o FROM Order o WHERE o.cuisineId = :cuisineId AND o.status = 'ACTIVE'")
    List<Order> findActiveByCuisineId(@Param("cuisineId") String cuisineId);

    @Query("SELECT o FROM Order o WHERE o.studentId = :studentId AND o.status = 'ACTIVE'")
    List<Order> findActiveByStudentId(@Param("studentId") String studentId);

    // 修改：使用 cuisine_id 和 student_id 字段检查重复下单
    @Query("SELECT COUNT(o) > 0 FROM Order o WHERE o.cuisineId = :cuisineId AND o.studentId = :studentId AND o.status = :status")
    boolean existsByCuisineIdAndStudentIdAndStatus(
            @Param("cuisineId") String cuisineId,
            @Param("studentId") String studentId,
            @Param("status") Order.OrderStatus status);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.cuisineId = :cuisineId AND o.status = 'ACTIVE'")
    int countActiveByCuisineId(@Param("cuisineId") String cuisineId);

    @Query("SELECT COUNT(o) > 0 FROM Order o WHERE o.studentId = :studentId AND o.status = 'ACTIVE'")
    boolean hasActiveOrdersByStudentId(@Param("studentId") String studentId);
}
