package com.yngs.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.common.Result;
import com.yngs.lab.dto.AnnouncementRequest;
import com.yngs.lab.service.AnnouncementService;
import com.yngs.lab.vo.AnnouncementVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 公告接口。 */
@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    public Result<IPage<AnnouncementVO>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        return Result.ok(announcementService.page(page, size, keyword));
    }

    @PostMapping
    public Result<AnnouncementVO> create(@Valid @RequestBody AnnouncementRequest request) {
        return Result.ok(announcementService.create(request));
    }

    @PutMapping("/{id}")
    public Result<AnnouncementVO> update(@PathVariable Long id, @Valid @RequestBody AnnouncementRequest request) {
        return Result.ok(announcementService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        announcementService.delete(id);
        return Result.ok();
    }
}
