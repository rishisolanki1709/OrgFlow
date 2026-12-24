package com.orgflow.orgflow.repository;

import com.orgflow.orgflow.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByStudentIdOrderByPaidAtDesc(Long studentId);
    List<Payment> findByPaidAtBetweenOrderByPaidAtDesc(LocalDateTime from, LocalDateTime to);
    List<Payment> findTop10ByOrderByPaidAtDesc();
    boolean existsByStudentId(Long studentId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p")
    BigDecimal sumAllAmounts();

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.student.id = :studentId")
    BigDecimal sumByStudentId(@Param("studentId") Long studentId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.paidAt >= :from and p.paidAt < :to")
    BigDecimal sumBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
