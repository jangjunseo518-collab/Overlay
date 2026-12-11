package com.overlay.overlay.dm.controller;

import com.overlay.overlay.dm.dto.DmSendRequest;
import com.overlay.overlay.dm.dto.DmSendToAvatarRequest;
import com.overlay.overlay.dm.dto.response.DmConversationDetailResponse;
import com.overlay.overlay.dm.dto.response.DmConversationResponse;
import com.overlay.overlay.dm.dto.response.DmMessageResponse;
import com.overlay.overlay.dm.service.DmService;
import com.overlay.overlay.global.resolver.CurrentUserId;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dm")
@RequiredArgsConstructor
public class DmController {

  private final DmService dmService;

  // 내 대화 목록 (활성 캐릭터 기준)
  @GetMapping("/conversations")
  public ResponseEntity<List<DmConversationResponse>> getConversations(
      @CurrentUserId Long userId
  ) {
    return ResponseEntity.ok(dmService.getMyConversations(userId));
  }

  // 안읽음 총합 (배지용)
  @GetMapping("/unread-count")
  public ResponseEntity<Map<String, Long>> getUnreadCount(
      @CurrentUserId Long userId
  ) {
    return ResponseEntity.ok(Map.of("unreadCount", dmService.getUnreadCount(userId)));
  }

  // 프로필에서 DM을 열 때: 이미 있는 방 ID (없으면 conversationId가 null)
  @GetMapping("/with/{avatarId}")
  public ResponseEntity<Map<String, Long>> findConversationWith(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId
  ) {
    Long conversationId = dmService.findConversationIdWith(userId, avatarId);
    Map<String, Long> body = new java.util.HashMap<>();
    body.put("conversationId", conversationId);
    return ResponseEntity.ok(body);
  }

  // 메시지 조회 / 폴링 (afterId: 새 메시지, beforeId: 이전 메시지)
  @GetMapping("/conversations/{conversationId}/messages")
  public ResponseEntity<DmConversationDetailResponse> getMessages(
      @CurrentUserId Long userId,
      @PathVariable Long conversationId,
      @RequestParam(required = false) Long afterId,
      @RequestParam(required = false) Long beforeId,
      @RequestParam(defaultValue = "30") int size,
      @RequestParam(defaultValue = "true") boolean markRead
  ) {
    return ResponseEntity.ok(
        dmService.getMessages(userId, conversationId, afterId, beforeId, size, markRead));
  }

  // 상대 캐릭터를 지정해 보내기 (방이 없으면 생성)
  @PostMapping("/messages")
  public ResponseEntity<DmMessageResponse> sendToAvatar(
      @CurrentUserId Long userId,
      @Valid @RequestBody DmSendToAvatarRequest request
  ) {
    DmMessageResponse response =
        dmService.sendToAvatar(userId, request.targetCharacterId(), request.content(),
            request.quoteCommentId(), request.quotePostId());
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  // 이미 있는 방으로 보내기
  @PostMapping("/conversations/{conversationId}/messages")
  public ResponseEntity<DmMessageResponse> sendToConversation(
      @CurrentUserId Long userId,
      @PathVariable Long conversationId,
      @Valid @RequestBody DmSendRequest request
  ) {
    DmMessageResponse response =
        dmService.sendToConversation(userId, conversationId, request.content(),
            request.quoteCommentId(), request.quotePostId());
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  // 방 나가기
  @DeleteMapping("/conversations/{conversationId}")
  public ResponseEntity<Void> leaveConversation(
      @CurrentUserId Long userId,
      @PathVariable Long conversationId
  ) {
    dmService.leaveConversation(userId, conversationId);
    return ResponseEntity.noContent().build();
  }
}