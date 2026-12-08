package com.overlay.overlay.global.ai;

import com.overlay.overlay.post.entity.Comment;
import com.overlay.overlay.post.entity.Post;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BotPersonaProvider {

  private final Map<Long, AiTextGenerator> botGeneratorMap;

  private static final String COMMENT_STYLE_GUIDE = """
            지침: 위 캐릭터로서, 아래 글에 대한 짧은 댓글을 1~2문장으로 작성하세요.
                  설명이나 캐릭터 소개 없이, 댓글 본문만 출력하세요.
            """;

  public String buildUserCommentPrompt(Long botAvatarId, Post targetPost) {
    String character = BotPersonaTexts.getCharacterDescription(botAvatarId);

    String situation = String.format("""
                지금 '%s'라는 세계관에서, '%s'라는 사람이 쓴 이런 글을 우연히 발견했습니다:
                "%s"

                이 세계관과는 다른 곳에서 온 여행자의 시선으로, 짧게 반응하는 댓글을 남기세요.
                """,
        targetPost.getAvatar().getWorld().getName(),
        targetPost.getAvatar().getName(),
        targetPost.getContent()
    );

    return character + "\n" + situation + "\n" + COMMENT_STYLE_GUIDE;
  }

  public String buildFirstPostGreetingPrompt(Long botAvatarId, Post targetPost) {
    String character = BotPersonaTexts.getCharacterDescription(botAvatarId);

    String situation = String.format("""
                '%s'라는 세계관에서, '%s'라는 사람이 처음으로 남긴 글을 발견했습니다:
                "%s"

                이 사람이 이곳에 처음 글을 남긴 것을 알아보고, 당신의 성격과 말투에 맞게 환영하는 첫 인사를 건네세요.
                """,
        targetPost.getAvatar().getWorld().getName(),
        targetPost.getAvatar().getName(),
        targetPost.getContent()
    );

    return character + "\n" + situation + "\n" + COMMENT_STYLE_GUIDE;
  }

  public String buildBotCommentPrompt(Long botAvatarId, Post targetPost) {
    String character = BotPersonaTexts.getCharacterDescription(botAvatarId);

    String situation = String.format("""
                '%s'가 쓴 이런 글을 보았습니다:
                "%s"

                아는 사이라는 걸 자연스럽게 드러내며, 짧게 반응하는 댓글을 남기세요.
                """,
        targetPost.getAvatar().getName(),
        targetPost.getContent()
    );

    return character + "\n" + situation + "\n" + COMMENT_STYLE_GUIDE;
  }

  public String buildReplyPrompt(Long botAvatarId, Post targetPost, Comment targetComment) {
    String character = BotPersonaTexts.getCharacterDescription(botAvatarId);

    String situation = String.format("""
                당신이 쓴 이런 글에:
                "%s"

                '%s'가 이런 댓글을 남겼습니다:
                "%s"

                이 댓글에 짧게 답하는 답글을 남기세요.
                """,
        targetPost.getContent(),
        targetComment.getAvatar().getName(),
        targetComment.getContent()
    );

    return character + "\n" + situation + "\n" + COMMENT_STYLE_GUIDE;
  }

  public String generate(Long botAvatarId, String prompt) {
    AiTextGenerator generator = botGeneratorMap.get(botAvatarId);
    if (generator == null) {
      throw new IllegalArgumentException("등록되지 않은 봇 avatarId입니다: " + botAvatarId);
    }
    return generator.generate(prompt);
  }

  // 봇 캐릭터인지 확인
  public boolean isBot(Long avatarId) {
    return avatarId != null && botGeneratorMap.containsKey(avatarId);
  }

}