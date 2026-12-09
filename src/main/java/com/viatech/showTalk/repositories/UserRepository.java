package com.viatech.showTalk.repositories;

import com.viatech.showTalk.entites.Role;
import com.viatech.showTalk.entites.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    Optional<Object> findByIdAndRole(Long id, Role role);

    boolean existsByIdAndRole(Long id, Role role);

    Optional<Object> findByIdAndRoleIn(Long id, Collection<Role> roles);
}
