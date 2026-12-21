package com.overlay.overlay.game.core.ap;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.game.core.time.DailyResetPolicy;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 아바타의 AP 를 읽고 더하고 쓴다. 지갑을 열 때마다 밀린 하루 지급분을 먼저 반영한다.
 * 처음 여는 아바타는 지갑이 만들어지면서 첫날 지급분을 받는다.
 * 시각(now)을 밖에서 받는 이유는 테스트에서 날짜를 정해 두고 확인하기 위해서다.
 * 서비스를 부르는 쪽은 Instant.now() 를 넘기면 된다.
 */
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
@Transactional
public class ApWalletService {

  private final GameApWalletRepository walletRepository;
  private final GameApLedgerRepository ledgerRepository;
  private final DailyResetPolicy resetPolicy;
  private final ApPolicy policy;

  /** 현재 AP (밀린 하루 지급분을 반영한 값) */
  public int balance(Long avatarId, Instant now) {
    return openWallet(avatarId, now).getAp();
  }

  /** 퀘스트 보상, 구매처럼 직접 늘리는 경우. 보유 상한을 넘을 수 있다. 바뀐 AP 를 돌려준다 */
  public int add(Long avatarId, int amount, ApReason reason, String ref, Instant now) {
    requirePositive(amount);
    GameApWallet wallet = openWallet(avatarId, now);
    wallet.change(amount);
    record(wallet, amount, reason, ref);
    return wallet.getAp();
  }

  /** AP 를 쓴다. 모자라면 InsufficientApException. 바뀐 AP 를 돌려준다 */
  public int spend(Long avatarId, int amount, ApReason reason, String ref, Instant now) {
    requirePositive(amount);
    GameApWallet wallet = openWallet(avatarId, now);
    if (wallet.getAp() < amount) {
      throw new InsufficientApException(wallet.getAp(), amount);
    }
    wallet.change(-amount);
    record(wallet, -amount, reason, ref);
    return wallet.getAp();
  }

  private GameApWallet openWallet(Long avatarId, Instant now) {
    LocalDate today = resetPolicy.dayKey(now);
    GameApWallet wallet = walletRepository.findForUpdate(avatarId).orElse(null);

    if (wallet == null) {
      int first = Math.min(policy.dailyGrant(), policy.cap());
      wallet = walletRepository.save(GameApWallet.create(avatarId, first, today));
      ledgerRepository.save(GameApLedger.create(avatarId, first, first, ApReason.INITIAL, null));
      return wallet;
    }

    ApGrantCalculator.Result result =
        ApGrantCalculator.grant(wallet.getAp(), wallet.getLastGrantDay(), today, policy);
    wallet.grantTo(result.balance(), today);
    if (result.granted() > 0) {
      record(wallet, result.granted(), ApReason.DAILY_GRANT, null);
    }
    return wallet;
  }

  private void record(GameApWallet wallet, int delta, ApReason reason, String ref) {
    ledgerRepository.save(
        GameApLedger.create(wallet.getAvatarId(), delta, wallet.getAp(), reason, ref));
  }

  private void requirePositive(int amount) {
    if (amount <= 0) {
      throw new IllegalArgumentException("AP 양은 1 이상이어야 합니다: " + amount);
    }
  }
}