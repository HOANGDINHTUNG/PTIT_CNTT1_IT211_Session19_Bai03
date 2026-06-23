package com.re.bai03.service;

import com.re.bai03.entity.RefreshToken;
import com.re.bai03.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class RefreshTokenService {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    // Thời gian hết hạn của Refresh Token (ví dụ: 30 ngày)
    private static final long REFRESH_TOKEN_EXPIRATION_MS = 2592000000L;

    /**
     * Tạo Refresh Token mới. deviceId được truyền vào từ request header "User-Agent" 
     * hoặc tạo mới bằng UUID nếu client không cung cấp.
     */
    @Transactional
    public RefreshToken createRefreshToken(Long userId, String deviceId) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        
        // Tạo token ngẫu nhiên
        refreshToken.setToken(UUID.randomUUID().toString());
        // Thiết lập thời gian hết hạn
        refreshToken.setExpiryDate(Instant.now().plusMillis(REFRESH_TOKEN_EXPIRATION_MS));
        
        // Gán deviceId từ client hoặc tạo UUID mới để định danh thiết bị
        if (deviceId == null || deviceId.isEmpty()) {
            deviceId = UUID.randomUUID().toString();
        }
        refreshToken.setDeviceId(deviceId);

        return refreshTokenRepository.save(refreshToken);
    }

    /**
     * Logout khỏi thiết bị hiện tại (Xoá token theo userId và deviceId)
     */
    @Transactional
    public void logout(Long userId, String deviceId) {
        refreshTokenRepository.deleteByUserIdAndDeviceId(userId, deviceId);
    }

    /**
     * Logout khỏi tất cả các thiết bị (Xoá toàn bộ token của User)
     */
    @Transactional
    public void logoutAllDevices(Long userId) {
        refreshTokenRepository.deleteAllByUserId(userId);
    }

    /**
     * Cơ chế tự động dọn dẹp các token đã hết hạn
     * Hàm này có thể được schedule để chạy ngầm mỗi ngày.
     */
    @Transactional
    public void cleanUpExpiredTokens() {
        refreshTokenRepository.deleteAllExpiredTokens(Instant.now());
        // System.out.println("Đã dọn dẹp các Refresh Tokens hết hạn.");
    }
}
