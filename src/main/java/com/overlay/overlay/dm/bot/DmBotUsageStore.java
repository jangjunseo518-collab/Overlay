package com.overlay.overlay.dm.bot;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

// 하루 단위 호출 카운터 (dm_bot_usage)
@Repository
public class DmBotUsageStore {

  @PersistenceContext
  private EntityManager em;

  // 한도 안이면 1 늘리고 true, 이미 한도면 false (한 문장으로 처리해서 동시에 호출해도 넘지 않는다)
  public boolean tryIncrement(String scope, LocalDate date, int limit) {
    if (limit <= 0) {
      return false;
    }
    int rows = em.createNativeQuery("""
            INSERT INTO dm_bot_usage (scope, usage_date, call_count)
            VALUES (:scope, :date, 1)
            ON CONFLICT (scope, usage_date)
            DO UPDATE SET call_count = dm_bot_usage.call_count + 1
            WHERE dm_bot_usage.call_count < :limit
            """)
        .setParameter("scope", scope)
        .setParameter("date", date)
        .setParameter("limit", limit)
        .executeUpdate();
    return rows > 0;
  }

  // 먼저 올린 카운터를 되돌린다
  public void decrement(String scope, LocalDate date) {
    em.createNativeQuery("""
            UPDATE dm_bot_usage SET call_count = call_count - 1
            WHERE scope = :scope AND usage_date = :date AND call_count > 0
            """)
        .setParameter("scope", scope)
        .setParameter("date", date)
        .executeUpdate();
  }

  public int count(String scope, LocalDate date) {
    List<?> rows = em.createNativeQuery("""
            SELECT call_count FROM dm_bot_usage WHERE scope = :scope AND usage_date = :date
            """)
        .setParameter("scope", scope)
        .setParameter("date", date)
        .getResultList();
    return rows.isEmpty() ? 0 : ((Number) rows.get(0)).intValue();
  }

  public int deleteOlderThan(LocalDate date) {
    return em.createNativeQuery("DELETE FROM dm_bot_usage WHERE usage_date < :date")
        .setParameter("date", date)
        .executeUpdate();
  }
}