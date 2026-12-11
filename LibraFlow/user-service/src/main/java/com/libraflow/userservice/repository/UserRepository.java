package com.libraflow.userservice.repository;

import com.libraflow.userservice.entity.UserAccount;
import com.libraflow.userservice.entity.UserRole;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;


public interface UserRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByEmail(String email);
    boolean existsByEmail(String email);

    @Query("""
            select u from UserAccount u
            where (:query is null or :query = '' or
                   lower(u.fullName) like lower(concat('%', :query, '%')) or
                   lower(u.email) like lower(concat('%', :query, '%')))
              and (:role is null or u.role = :role)
            """)
    Page<UserAccount> search(@Param("query") String query, @Param("role") UserRole role, Pageable pageable);

    long countByRole(UserRole role);
    long countByCreatedAtGreaterThanEqual(java.time.Instant createdAt);
}
