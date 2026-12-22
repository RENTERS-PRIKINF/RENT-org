package com.rent.rentsite.repository;

import com.rent.rentsite.entity.User;
import com.rent.rentsite.entity.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Page<User> findByRole(UserRole role, Pageable p);

    Page<User> findByEmail(String email, Pageable p);

    boolean existsByEmail(String email);
    
    java.util.Optional<User> findByEmail(String email);
}