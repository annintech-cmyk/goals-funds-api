package com.annintech.goalsfunds.repository;

import com.annintech.goalsfunds.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data writes the SQL for us. findByEmail is generated from the method name:
 * SELECT * FROM app_users WHERE email = ?
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);
}
