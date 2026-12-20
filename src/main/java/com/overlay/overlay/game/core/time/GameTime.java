package com.overlay.overlay.game.core.time;

/**
 * 게임 시계가 계산한 한 시점.
 *
 * @param dayIndex  기준 시각(epoch)부터 센 게임 일자. epoch 이전이면 음수
 * @param slot      그날의 시간대
 * @param slotIndex epoch부터 센 전체 시간대 번호 (dayIndex * 6 + slot 순서)
 */
public record GameTime(long dayIndex, TimeSlot slot, long slotIndex) {

}