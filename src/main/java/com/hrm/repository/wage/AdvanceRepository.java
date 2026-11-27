package com.hrm.repository.wage;

import com.hrm.Entity.wage.Advance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AdvanceRepository extends JpaRepository<Advance, Integer> {
    @Query("SELECT a FROM Advance a WHERE" +
            "(:status IS NULL OR a.status = :status) AND" +
            "(:id IS NULL OR a.employee.id = :id) AND " +
            "(:name IS NULL OR a.employee.name LIKE %:name%)")
    Page<Advance> findByNameAndStatus
            (String name, Integer status, Integer id, Pageable pageable);

    @Query("SELECT COUNT(a) FROM Advance a WHERE " +
            "(:id IS NULL OR a.employee.id = :id) AND " +
            "(:time IS NULL OR (FUNCTION('MONTH', a.requestTime) = FUNCTION('MONTH', :time) " +
            "AND FUNCTION('YEAR', a.requestTime) = FUNCTION('YEAR', :time)))")
    int countAdvanceMonth(Integer id, LocalDateTime time);

    @Query("SELECT SUM(money) FROM Advance a WHERE" +
            "(:status IS NULL OR a.status = :status) AND" +
            "(:startRequestTime IS NULL OR a.requestTime >= :startRequestTime) AND" +
            "(:endRequestTime IS NULL OR a.requestTime <= :endRequestTime) AND" +
            "(:id IS NULL OR a.employee.id = :id)")
    int money(Integer id, Integer status, LocalDateTime startRequestTime, LocalDateTime endRequestTime);

    @Query("SELECT COALESCE(SUM(a.money), 0) FROM Advance a WHERE " +
            "a.status = 1 AND " +
            "a.requestTime >= :startRequestTime AND " +
            "a.requestTime <= :endRequestTime AND " +
            "a.employee.id = :id")
    long totalApprovedMoney(Integer id, LocalDateTime startRequestTime, LocalDateTime endRequestTime);

    // số phiếu ứng lương theo trạng thái (dùng cho dashboard)
    long countByStatus(int status);

    /** Batch load cho tính lương hàng loạt (tránh N+1). */
    @Query("SELECT a FROM Advance a WHERE a.status = 1 AND a.employee.id IN :ids " +
            "AND a.requestTime >= :start AND a.requestTime <= :end")
    List<Advance> findApprovedByEmployeeIdInAndTime(List<Integer> ids,
                                                     java.time.LocalDateTime start,
                                                     java.time.LocalDateTime end);
}
