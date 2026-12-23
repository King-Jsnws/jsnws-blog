package com.vates.server.controller;

import com.vates.server.common.Result;
import com.vates.server.entity.Label;
import com.vates.server.entity.Sort;
import com.vates.server.service.TaxonomyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 分类与标签域接口：前台分类树、后台分类/标签维护。
 */
@RestController
public class TaxonomyController {

    private final TaxonomyService taxonomyService;

    public TaxonomyController(TaxonomyService taxonomyService) {
        this.taxonomyService = taxonomyService;
    }

    /** 分类信息（含分类文章数、标签及标签文章数），按 priority 升序 */
    @GetMapping("/webInfo/getSortInfo")
    public Result<List<Sort>> getSortInfo() {
        return Result.ok(taxonomyService.getSortInfo());
    }

    /** 分类与标签（后台文章编辑用） */
    @GetMapping("/webInfo/listSortAndLabel")
    public Result<Map<String, Object>> listSortAndLabel() {
        return Result.ok(taxonomyService.listSortAndLabel());
    }

    @PostMapping("/webInfo/saveSort")
    public Result<Void> saveSort(@RequestBody Sort sort) {
        taxonomyService.saveSort(sort);
        return Result.ok();
    }

    @PostMapping("/webInfo/updateSort")
    public Result<Void> updateSort(@RequestBody Sort sort) {
        taxonomyService.updateSort(sort);
        return Result.ok();
    }

    @PostMapping("/webInfo/deleteSort")
    public Result<Void> deleteSort(@RequestParam("id") Long id) {
        taxonomyService.deleteSort(id);
        return Result.ok();
    }

    @PostMapping("/webInfo/saveLabel")
    public Result<Void> saveLabel(@RequestBody Label label) {
        taxonomyService.saveLabel(label);
        return Result.ok();
    }

    @PostMapping("/webInfo/updateLabel")
    public Result<Void> updateLabel(@RequestBody Label label) {
        taxonomyService.updateLabel(label);
        return Result.ok();
    }

    @PostMapping("/webInfo/deleteLabel")
    public Result<Void> deleteLabel(@RequestParam("id") Long id) {
        taxonomyService.deleteLabel(id);
        return Result.ok();
    }
}
