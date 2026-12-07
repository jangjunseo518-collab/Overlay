package com.overlay.overlay.dm.repository;

import com.overlay.overlay.dm.entity.DmMessage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DmMessageRepository extends JpaRepository<DmMessage, Long> {
}