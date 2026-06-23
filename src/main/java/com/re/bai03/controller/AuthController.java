package com.re.bai03.controller;

import com.re.bai03.service.RefreshTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private RefreshTokenService refreshTokenService;

    // Giả sử có một Authentication/User object để lấy userId. 
    // Trong Spring Security, thường lấy từ SecurityContextHolder.
    // Ở đây ta mô phỏng bằng cách truyền userId qua request parameter hoặc body cho đơn giản.
    
    /**
     * Đăng xuất khỏi thiết bị hiện tại
     * Cập nhật endpoint /api/auth/logout hiện có để nhận thêm deviceId từ header hoặc body
     */
    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            @RequestParam("userId") Long userId,
            @RequestHeader(value = "Device-Id", required = false) String deviceId) {
        
        if (deviceId == null) {
            return ResponseEntity.badRequest().body("Device-Id is required for specific device logout");
        }
        
        refreshTokenService.logout(userId, deviceId);
        return ResponseEntity.ok("Successfully logged out from the current device.");
    }

    /**
     * Đăng xuất khỏi TẤT CẢ các thiết bị
     */
    @PostMapping("/logoutAllDevices")
    public ResponseEntity<String> logoutAllDevices(@RequestParam("userId") Long userId) {
        refreshTokenService.logoutAllDevices(userId);
        return ResponseEntity.ok("Successfully logged out from all devices.");
    }
}
