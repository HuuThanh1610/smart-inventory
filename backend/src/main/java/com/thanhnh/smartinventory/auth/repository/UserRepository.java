package com.thanhnh.smartinventory.auth.repository;

import com.thanhnh.smartinventory.auth.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @Query("""
            select distinct u from User u
            left join fetch u.warehouses w
            where u.username = :username and u.deletedAt is null
            """)
    Optional<User> findByUsernameWithWarehouses(@Param("username") String username);

    @Query("""
            select distinct u from User u
            left join fetch u.warehouses w
            where u.id = :id and u.deletedAt is null
            """)
    Optional<User> findByIdWithWarehouses(@Param("id") UUID id);
}
