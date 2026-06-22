package com.softlend.backend.repository;

import com.softlend.backend.entity.Offer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OfferRepository extends JpaRepository<Offer, Long> {
    List<Offer> findByCustomerId(Long customerId);
}
