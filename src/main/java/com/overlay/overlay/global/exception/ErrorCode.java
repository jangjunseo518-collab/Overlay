package com.overlay.overlay.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

  // User 관련
  DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 존재하는 이메일입니다."),
  DUPLICATE_NICKNAME(HttpStatus.CONFLICT, "이미 존재하는 닉네임입니다."),
  USER_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 사용자입니다."),
  NO_ACTIVE_AVATAR(HttpStatus.NOT_FOUND, "활성화된 캐릭터가 없습니다. 캐릭터를 먼저 만들어주세요."),

  //회원가입
  EMAIL_NOT_VERIFIED(HttpStatus.FORBIDDEN, "이메일 인증이 완료되지 않았습니다. 메일함을 확인해주세요."),
  INVALID_VERIFICATION_TOKEN(HttpStatus.BAD_REQUEST, "유효하지 않은 인증 토큰입니다."),
  ALREADY_VERIFIED(HttpStatus.BAD_REQUEST, "이미 인증된 계정입니다."),

  // 로그인 관련
  LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 일치하지 않습니다."),
  UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),

  // World 관련
  WORLD_LIMIT_EXCEEDED(HttpStatus.FORBIDDEN, "세계관은 최대 2개까지 생성할 수 있습니다."),
  WORLD_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 세계관입니다."),
  WORLD_FORBIDDEN(HttpStatus.FORBIDDEN, "본인이 생성한 세계관만 수정할 수 있습니다."),
  WORLD_HAS_AVATARS(HttpStatus.CONFLICT, "캐릭터가 존재하는 세계관은 삭제할 수 없습니다."),

  // Avatar 관현
  AVATAR_LIMIT_EXCEEDED(HttpStatus.FORBIDDEN, "케릭터는 최대 2개까지 생성할 수 있습니다."),
  AVATAR_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 캐릭터 입니다."),
  AVATAR_FORBIDDEN(HttpStatus.FORBIDDEN, "본인 소유 아바타만 사용할 수 있습니다."),
  INVALID_AVATAR_NAME(HttpStatus.BAD_REQUEST, "아바타의 이름은 1자 이상 30자 이하여야 합니다."),
  AVATAR_NAME_TOO_LONG(HttpStatus.BAD_REQUEST, "아바타의 이름은 1자 이상 30자 이하여야 합니다."),
  AVATAR_BIO_TOO_LONG(HttpStatus.BAD_REQUEST, "아바타 소개글은 500자 이하여야 합니다."),

  //팔로우
  CANNOT_FOLLOW_SELF(HttpStatus.BAD_REQUEST, "자기 자신을 팔로우할 수 없습니다."),

  // Post
  POST_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 포스트입니다."),
  POST_FORBIDDEN(HttpStatus.FORBIDDEN, "본인이 작성한 포스트만 수정/삭제할 수 있습니다."),
  INVALID_POST_CONTENT(HttpStatus.BAD_REQUEST, "포스트 내용을 입력해주세요."),
  POST_CONTENT_TOO_LONG(HttpStatus.BAD_REQUEST, "포스트는 1000자 이내로 작성해주세요."),

  //댓글
  COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 댓글입니다."),
  COMMENT_FORBIDDEN(HttpStatus.FORBIDDEN, "본인이 작성한 댓글만 수정/삭제할 수 있습니다."),

  //게임
  GAME_ZONE_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 게임 세계관입니다."),
  GAME_PLACE_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 장소입니다."),
  GAME_NO_START_PLACE(HttpStatus.CONFLICT, "이 세계관은 아직 시작 장소가 정해지지 않았습니다."),
  GAME_MOVE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "갈 수 없는 장소입니다."),
  GAME_LEVEL_TOO_LOW(HttpStatus.FORBIDDEN, "레벨이 부족해서 갈 수 없습니다."),
  GAME_AP_INSUFFICIENT(HttpStatus.CONFLICT, "AP가 부족합니다."),
  GAME_NPC_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 NPC입니다."),
  GAME_NPC_NOT_HERE(HttpStatus.CONFLICT, "이 NPC는 지금 이곳에 없습니다."),
  GAME_CHAT_MESSAGE_INVALID(HttpStatus.BAD_REQUEST, "메시지를 입력해 주세요. 너무 긴 메시지는 보낼 수 없습니다."),

  //예상치 못한 예외
  INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생 했습니다."),

  //관리자
  ADMIN_ONLY(HttpStatus.FORBIDDEN, "관리자만 사용할 수 있습니다."),

  //신고
  INVALID_REPORT_TARGET(HttpStatus.BAD_REQUEST, "존재하지 않는 신고 대상입니다."),

  //DM
  DM_CONTENT_EMPTY(HttpStatus.BAD_REQUEST, "메시지 내용을 입력해주세요."),
  DM_CONTENT_TOO_LONG(HttpStatus.BAD_REQUEST, "메시지는 1000자 이내로 작성해주세요."),
  DM_CANNOT_SEND_SELF(HttpStatus.BAD_REQUEST, "자기 자신에게는 메시지를 보낼 수 없습니다."),
  DM_PARTNER_LEFT(HttpStatus.CONFLICT, "상대방이 나간 대화방입니다."),
  DM_CONVERSATION_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 대화방입니다."),
  DM_FORBIDDEN(HttpStatus.FORBIDDEN, "참여 중인 대화방만 이용할 수 있습니다."),
  DM_BOT_PENDING_LIMIT(HttpStatus.TOO_MANY_REQUESTS,
      "봇이 답장하기 전에는 메시지를 연속으로 10개까지만 보낼 수 있습니다."),
  DM_QUOTE_INVALID(HttpStatus.BAD_REQUEST, "인용할 수 없는 댓글입니다."),

  //봇 소개
  BOT_NOTE_INVALID_TARGET(HttpStatus.BAD_REQUEST, "봇 캐릭터에게만 소개를 남길 수 있습니다."),

  //봇 호감도
  AFFINITY_INVALID_TARGET(HttpStatus.BAD_REQUEST, "봇 캐릭터와의 호감도만 확인할 수 있습니다."),

  //토큰
  INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않거나 만료된 토큰입니다. 다시 로그인해주세요.");

  private final HttpStatus status;
  private final String message;


}
