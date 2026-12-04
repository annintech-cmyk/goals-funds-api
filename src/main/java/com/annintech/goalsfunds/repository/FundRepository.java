package com.annintech.goalsfunds.repository;

import com.annintech.goalsfunds.entity.Fund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FundRepository extends JpaRepository<Fund, Long> {

    /** The single fund (payment) with the biggest amount. Spring Data writes the SQL from the name. */
    Optional<Fund> findTopByOrderByFundAmountDesc();
}
