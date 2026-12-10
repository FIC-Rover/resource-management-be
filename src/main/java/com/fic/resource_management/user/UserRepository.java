package com.fic.resource_management.user;

import com.fic.resource_management.user.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByDepartment_Id(Long departmentId);

    Page<User> findByDepartment_Id(Long departmentId, Pageable pageable);

    @Query("SELECT u FROM Project p JOIN p.members u WHERE p.id = :projectId ORDER BY u.id")
    Page<User> findByProjectId(@Param("projectId") Long projectId, Pageable pageable);
}
