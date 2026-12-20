package com.overlay.overlay.dm;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.dm.service.DmService;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@AutoConfigureMockMvc
@Transactional
class DmControllerTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();

  @Autowired MockMvc mockMvc;
  @Autowired DmService dmService;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  World world;
  User userA;
  User userB;
  Avatar avatarA;
  Avatar avatarB;

  @BeforeEach
  void setUp() {
    User creator = saveUser();
    world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(creator)
        .build());
    userA = saveUser();
    avatarA = saveAvatar(userA, "에이");
    userB = saveUser();
    avatarB = saveAvatar(userB, "비");
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("c" + n + "@test.com")
        .password("pw")
        .nickname("c" + n)
        .build());
  }

  private Avatar saveAvatar(User user, String name) {
    Avatar avatar = avatarRepository.save(Avatar.builder()
        .user(user).world(world).name(name).bio("소개").build());
    user.changeActiveAvatar(avatar);
    return avatar;
  }

  private RequestPostProcessor loginAs(User user) {
    return authentication(new UsernamePasswordAuthenticationToken(user.getId(), null, List.of()));
  }

  @Test
  void 로그인_없이_호출하면_401을_돌려준다() throws Exception {
    mockMvc.perform(get("/api/dm/unread-count"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void 로그인한_사용자가_메시지를_보내면_201과_방_정보를_돌려준다() throws Exception {
    String body = "{\"targetCharacterId\":" + avatarB.getId() + ",\"content\":\"안녕\"}";

    mockMvc.perform(post("/api/dm/messages")
            .with(loginAs(userA))
            .contentType(MediaType.APPLICATION_JSON)
            .content(body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.conversationId").isNumber())
        .andExpect(jsonPath("$.content").value("안녕"))
        .andExpect(jsonPath("$.mine").value(true));
  }

  @Test
  void 빈_내용을_보내면_400을_돌려준다() throws Exception {
    String body = "{\"targetCharacterId\":" + avatarB.getId() + ",\"content\":\"   \"}";

    mockMvc.perform(post("/api/dm/messages")
            .with(loginAs(userA))
            .contentType(MediaType.APPLICATION_JSON)
            .content(body))
        .andExpect(status().isBadRequest());
  }

  @Test
  void 참여하지_않은_사용자가_방을_열면_403을_돌려준다() throws Exception {
    Long convId = dmService.sendToAvatar(userA.getId(), avatarB.getId(), "비밀", null).conversationId();
    User userC = saveUser();
    saveAvatar(userC, "씨");

    mockMvc.perform(get("/api/dm/conversations/" + convId + "/messages")
            .with(loginAs(userC)))
        .andExpect(status().isForbidden());
  }
}