package com.yngs.lab.controller;

import com.yngs.lab.common.Result;
import com.yngs.lab.dto.LaboratoryRequest;
import com.yngs.lab.service.LaboratoryService;
import com.yngs.lab.vo.LaboratoryVO;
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

import java.util.List;

/** 实验室接口。 */
@RestController
@RequestMapping("/api/laboratories")
public class LaboratoryController {

    private final LaboratoryService laboratoryService;

    public LaboratoryController(LaboratoryService laboratoryService) {
        this.laboratoryService = laboratoryService;
    }

    @GetMapping
    public Result<List<LaboratoryVO>> list(@RequestParam(required = false) String keyword) {
        return Result.ok(laboratoryService.list(keyword));
    }

    @PostMapping
    public Result<LaboratoryVO> create(@Valid @RequestBody LaboratoryRequest request) {
        return Result.ok(laboratoryService.create(request));
    }

    @PutMapping("/{id}")
    public Result<LaboratoryVO> update(@PathVariable Long id, @Valid @RequestBody LaboratoryRequest request) {
        return Result.ok(laboratoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        laboratoryService.delete(id);
        return Result.ok();
    }
}
