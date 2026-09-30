package com.truyen24h.controller;

import com.truyen24h.model.DeviceFingerprintLog;
import com.truyen24h.repository.DeviceFingerprintLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AdminController {

    private final DeviceFingerprintLogRepository fingerprintLogRepository;

    @GetMapping("/antibot/stats")
    public ResponseEntity<Map<String, Object>> getAntiBotStats() {
        long totalLogs = fingerprintLogRepository.count();
        long blockedCount = fingerprintLogRepository.countByAllowedFalse();
        List<DeviceFingerprintLog> recentLogs = fingerprintLogRepository.findTop50ByOrderByCreatedAtDesc();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRequests", totalLogs);
        stats.put("blockedBots", blockedCount);
        stats.put("allowedRequests", totalLogs - blockedCount);
        stats.put("blockRatePercent", totalLogs > 0 ? (blockedCount * 100.0 / totalLogs) : 0);
        stats.put("recentLogs", recentLogs);

        return ResponseEntity.ok(stats);
    }
}
