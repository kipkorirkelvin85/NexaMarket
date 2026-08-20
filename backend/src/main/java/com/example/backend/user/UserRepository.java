package com.example.backend.user;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import com.example.backend.role.RoleName;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "roles")
    Optional<User> findWithRolesByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "roles")
    Optional<User> findWithRolesById(Long id);

    @EntityGraph(attributePaths = "roles")
    @Query("select distinct u from User u order by u.id")
    List<User> findAllWithRoles();

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    @EntityGraph(attributePaths = "roles")
    @Query("select distinct u from User u join u.roles r where r.name = :roleName and u.status = com.example.backend.user.UserStatus.ACTIVE")
    List<User> findActiveUsersByRoleName(@Param("roleName") RoleName roleName);
}
