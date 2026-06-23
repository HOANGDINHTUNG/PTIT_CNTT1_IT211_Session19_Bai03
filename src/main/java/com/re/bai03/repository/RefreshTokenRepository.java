package com.re.bai03.repository;

import com.re.bai03.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByToken(String token);

    // Xóa tất cả các token của một user dựa trên userId
    @Modifying
    @Query("DELETE FROM RefreshToken r WHERE r.userId = :userId")
    void deleteAllByUserId(Long userId);

    // Xóa một token cụ thể dựa trên userId và deviceId
    @Modifying
    @Query("DELETE FROM RefreshToken r WHERE r.userId = :userId AND r.deviceId = :deviceId")
    void deleteByUserIdAndDeviceId(Long userId, String deviceId);

    // Xóa tất cả các token đã hết hạn
    @Modifying
    @Query("DELETE FROM RefreshToken r WHERE r.expiryDate < :now")
    void deleteAllExpiredTokens(Instant now);
}
