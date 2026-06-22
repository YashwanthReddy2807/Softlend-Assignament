package com.softlend.backend.repository;

import com.softlend.backend.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    boolean existsByMobile(String mobile);
}
