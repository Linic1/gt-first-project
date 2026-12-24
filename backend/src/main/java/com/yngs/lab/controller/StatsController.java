package com.yngs.lab.controller;

import com.yngs.lab.common.Result;
import com.yngs.lab.service.StatsService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** 统计报表与 CSV 导出接口（中文文件名用 RFC5987 编码）。 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(statsService.overview());
    }

    @GetMapping("/export/equipment")
    public ResponseEntity<byte[]> exportEquipment() {
        return csvResponse(statsService.exportEquipmentCsv(), "设备台账.csv");
    }

    @GetMapping("/export/borrow")
    public ResponseEntity<byte[]> exportBorrow() {
        return csvResponse(statsService.exportBorrowCsv(), "借用记录.csv");
    }

    private ResponseEntity<byte[]> csvResponse(byte[] content, String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build());
        headers.setContentLength(content.length);
        return ResponseEntity.ok().headers(headers).body(content);
    }
}
