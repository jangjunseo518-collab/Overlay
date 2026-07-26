package com.overlay.overlay.user.repository;

import com.overlay.overlay.user.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
 Optional<User> findByEmail(String email);
 Optional<User> findByNickname(String nickname);
 Optional<User> findByVerificationToken(String token);
}
