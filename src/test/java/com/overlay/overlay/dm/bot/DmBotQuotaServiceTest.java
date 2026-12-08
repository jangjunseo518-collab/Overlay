package com.overlay.overlay.dm.bot;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.IntegrationTestSupport;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@TestPropertySource(properties = {
    "dm.bot.key-daily-limit=3",
    "dm.bot.key-minute-limit=1000",
    "dm.bot.user-daily-limit=2"})
class DmBotQuotaServiceTest extends IntegrationTestSupport {

  private static final Long DAON = 1000L;
  private static final Long MELO = 1002L;

  @Autowired DmBotQuotaService quotaService;
  @Autowired DmBotUsageStore usageStore;

  @Test
  void 사용자는_하루_한도까지만_쓸_수_있다() {
    assertThat(quotaService.tryAcquire(DAON, 101L)).isEqualTo(DmBotQuotaService.Result.OK);
    assertThat(quotaService.tryAcquire(DAON, 101L)).isEqualTo(DmBotQuotaService.Result.OK);
    assertThat(quotaService.tryAcquire(DAON, 101L))
        .isEqualTo(DmBotQuotaService.Result.USER_LIMIT);

    assertThat(quotaService.usedToday("user:101")).isEqualTo(2);
    assertThat(quotaService.usedToday("key:daon")).isEqualTo(2);   // 거절된 호출은 키 몫을 쓰지 않는다
  }

  @Test
  void 키_그룹은_하루_한도까지만_쓸_수_있고_거절되면_사용자_몫을_되돌린다() {
    assertThat(quotaService.tryAcquire(DAON, 201L)).isEqualTo(DmBotQuotaService.Result.OK);
    assertThat(quotaService.tryAcquire(DAON, 202L)).isEqualTo(DmBotQuotaService.Result.OK);
    assertThat(quotaService.tryAcquire(DAON, 203L)).isEqualTo(DmBotQuotaService.Result.OK);

    assertThat(quotaService.tryAcquire(DAON, 204L)).isEqualTo(DmBotQuotaService.Result.KEY_LIMIT);

    assertThat(quotaService.usedToday("key:daon")).isEqualTo(3);
    assertThat(quotaService.usedToday("user:204")).isZero();   // 되돌려졌다
  }

  @Test
  void 키_그룹마다_따로_센다() {
    quotaService.tryAcquire(DAON, 301L);
    quotaService.tryAcquire(DAON, 302L);
    quotaService.tryAcquire(DAON, 303L);

    assertThat(quotaService.tryAcquire(MELO, 304L)).isEqualTo(DmBotQuotaService.Result.OK);
    assertThat(quotaService.usedToday("key:melo")).isEqualTo(1);
  }

  @Test
  void 같은_키를_쓰는_다른_봇은_한도를_함께_쓴다() {
    quotaService.tryAcquire(1000L, 401L);   // 다온
    quotaService.tryAcquire(1003L, 402L);   // 그론(같은 키)
    quotaService.tryAcquire(1000L, 403L);

    assertThat(quotaService.tryAcquire(1003L, 404L))
        .isEqualTo(DmBotQuotaService.Result.KEY_LIMIT);
  }

  @Test
  void 오래된_카운터는_정리된다() {
    LocalDate today = LocalDate.now(DmBotQuotaService.PACIFIC);
    usageStore.tryIncrement("key:daon", today.minusDays(10), 100);
    usageStore.tryIncrement("key:daon", today, 100);

    int deleted = usageStore.deleteOlderThan(today.minusDays(7));

    assertThat(deleted).isEqualTo(1);
    assertThat(usageStore.count("key:daon", today)).isEqualTo(1);
  }
}