package com.softlend.backend.repository;

import com.softlend.backend.entity.CreditGap;
import com.softlend.backend.entity.GapStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditGapRepository extends JpaRepository<CreditGap, Long> {
    List<CreditGap> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<CreditGap> findByCustomerIdAndStatus(Long customerId, GapStatus status);
}
