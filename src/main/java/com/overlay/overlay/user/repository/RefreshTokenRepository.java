package com.overlay.overlay.user.repository;

import com.overlay.overlay.user.entity.RefreshToken;
import com.overlay.overlay.user.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

  Optional<RefreshToken> findByToken(String token);

  void deleteByUser(User user);

}