package com.overlay.overlay.avatar.dto.response;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.world.entity.World;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class AvatarResponseTest {

  private AvatarResponse responseOf(Long ownerUserId) {
    User owner = User.builder().email("o@test.com").password("pw").nickname("o").build();
    ReflectionTestUtils.setField(owner, "id", ownerUserId);
    World world = World.builder().name("세계").description("설명").creator(owner).build();
    Avatar avatar = Avatar.builder().user(owner).world(world).name("캐릭터").bio("소개").build();
    return AvatarResponse.from(avatar, 0, 0, false);
  }

  @Test
  void 관리자_계정의_캐릭터는_봇이다() {
    assertThat(responseOf(1000L).isBot()).isTrue();
  }

  @Test
  void 일반_사용자의_캐릭터는_봇이_아니다() {
    assertThat(responseOf(1002L).isBot()).isFalse();
  }
}