package com.overlay.overlay.user.service.impl;

import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.service.AvatarService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.global.mail.MailService;
import com.overlay.overlay.user.dto.response.UserResponse;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.user.service.UserService;
import java.util.Random;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicUserServiceImpl implements UserService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final AvatarRepository avatarRepository;
  private final AvatarService avatarService;
  private final MailService mailService;

  @Override
  @Transactional
  public User signUp(String email, String password, String nickname) {
    log.info("[User] 회원가입 요청: email={}, nickname={}", email, nickname);

    if(userRepository.findByEmail(email).isPresent()){
      throw new CustomException(ErrorCode.DUPLICATE_EMAIL);
    }
    if (userRepository.findByNickname(nickname).isPresent()) {
      throw new CustomException(ErrorCode.DUPLICATE_NICKNAME);
    }
    String encode = passwordEncoder.encode(password);

    String verificationCode = generateVerificationCode();

    User user = User.builder()
        .email(email)
        .password(encode)
        .nickname(nickname)
        .isVerified(false)
        .verificationToken(verificationCode)
        .build();

    User saved = userRepository.save(user);

    mailService.sendVerificationEmail(email, verificationCode);

    log.info("[User] 회원가입 완료: userId={}, email={}", saved.getId(), saved.getEmail());

    return saved;
  }

  @Override
  public AvatarResponse getActiveAvatar(Long userId) {
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    Avatar activeAvatar = user.getActiveAvatar();
    if (activeAvatar == null) {
      throw new CustomException(ErrorCode.NO_ACTIVE_AVATAR);
    }

    return avatarService.getAvatar(activeAvatar.getId(), userId);
  }

  @Override
  @Transactional
  public void changeActiveAvatar(Long userId, Long avatarId) {
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    if (!avatar.getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.AVATAR_FORBIDDEN);
    }

    user.changeActiveAvatar(avatar);
  }

  @Override
  @Transactional
  public void deleteAccount(Long userId, String password) {
    log.info("[User] 계정 삭제 요청: userId={}", userId);

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    if (!passwordEncoder.matches(password, user.getPassword())) {
      throw new CustomException(ErrorCode.LOGIN_FAILED);
    }

    userRepository.delete(user);

    log.info("[User] 계정 삭제 완료: userId={}", userId);
  }

  @Override
  public UserResponse getMe(Long userId) {
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    return UserResponse.from(user);
  }
  private String generateVerificationCode() {
    Random random = new Random();
    int code = 100000 + random.nextInt(900000);
    return String.valueOf(code);
  }
}