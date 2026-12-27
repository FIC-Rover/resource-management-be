package com.fic.resource_management.user;

import com.fic.resource_management.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @Query(value = "SELECT id FROM auth.users WHERE lower(email) = :email AND deleted_at IS NULL", nativeQuery = true)
    Optional<UUID> findAuthUserIdByEmail(@Param("email") String email);
}
