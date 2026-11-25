package com.ski.controller;

import com.ski.common.LogOperation;
import com.ski.common.PageResult;
import com.ski.common.R;
import com.ski.common.RequireRole;
import com.ski.service.CommonService;
import com.ski.service.FileService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** 公告、字典、文件上传 */
@RestController
@RequestMapping("/api")
public class CommonController {

    private final CommonService commonService;
    private final FileService fileService;

    public CommonController(CommonService commonService, FileService fileService) {
        this.commonService = commonService;
        this.fileService = fileService;
    }

    @GetMapping("/notice/page")
    @RequireRole({"operator"})
    public R<PageResult<Map<String, Object>>> noticePage(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size,
                                                         @RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) String targetRole,
                                                         @RequestParam(required = false) Integer status) {
        return R.ok(commonService.noticePage(page, size, keyword, targetRole, status));
    }

    /** 前台公告 */
    @GetMapping("/public/notice/list")
    public R<List<Map<String, Object>>> publicNotices(@RequestParam(defaultValue = "5") int limit) {
        return R.ok(commonService.publicNotices(limit));
    }

    /** 需求文档 5.2 约定的入口路径，与 /notice/page 等价 */
    @GetMapping("/notice/list")
    public R<PageResult<Map<String, Object>>> noticeList(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size,
                                                         @RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) String targetRole,
                                                         @RequestParam(required = false) Integer status) {
        return R.ok(commonService.noticePage(page, size, keyword, targetRole, status));
    }

    @PostMapping("/notice")
    @RequireRole({"operator"})
    @LogOperation(module = "公告管理", action = "新建公告")
    public R<Long> saveNotice(@RequestBody Map<String, Object> body) {
        return R.ok(commonService.saveNotice(body));
    }

    @PutMapping("/notice/{id}")
    @RequireRole({"operator"})
    @LogOperation(module = "公告管理", action = "修改公告")
    public R<Void> updateNotice(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        commonService.updateNotice(id, body);
        return R.ok();
    }

    @DeleteMapping("/notice/{id}")
    @RequireRole({"operator"})
    @LogOperation(module = "公告管理", action = "删除公告")
    public R<Void> deleteNotice(@PathVariable Long id) {
        commonService.deleteNotice(id);
        return R.ok();
    }

    @GetMapping("/dict/{type}")
    public R<List<Map<String, Object>>> dict(@PathVariable String type) {
        return R.ok(commonService.dict(type));
    }

    @PostMapping("/file/upload")
    public R<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                         @RequestParam(value = "bizType", required = false) String bizType) {
        return R.ok(fileService.upload(file, bizType));
    }
}
