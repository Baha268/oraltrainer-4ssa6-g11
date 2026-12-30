package com.oraltrainer.userservice.repository;

import com.oraltrainer.userservice.entity.CodeRole;
import com.oraltrainer.userservice.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByCode(CodeRole code);
    boolean existsByCode(CodeRole code);
}
