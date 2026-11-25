package com.ski.service;

import com.ski.common.BizException;
import com.ski.common.UserContext;
import com.ski.config.UploadPaths;
import com.ski.entity.SysFile;
import com.ski.mapper.SysFileMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 文件上传：保存到项目根 uploads/{bizType}/{yyyyMM}/，返回可直接访问的相对 URL。
 * 需求要求所有图片走上传组件、不使用外链，因此这里同时写 sys_file 便于清理。
 */
@Service
public class FileService {

    private static final Set<String> ALLOW = new HashSet<>(Arrays.asList(
            "jpg", "jpeg", "png", "webp", "gif", "bmp"));

    private final SysFileMapper fileMapper;

    @Value("${app.upload-dir:../uploads}")
    private String uploadDir;

    public FileService(SysFileMapper fileMapper) {
        this.fileMapper = fileMapper;
    }

    public Map<String, Object> upload(MultipartFile file, String bizType) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "上传文件为空");
        }
        String origin = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = origin.contains(".")
                ? origin.substring(origin.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOW.contains(ext)) {
            throw new BizException(400, "仅支持 jpg / png / webp / gif 图片，当前为 " + ext);
        }
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String type = (bizType == null || bizType.isBlank()) ? "common" : bizType.replaceAll("[^a-zA-Z]", "");
        String name = UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "." + ext;
        try {
            Path dir = UploadPaths.resolve(uploadDir).resolve(type).resolve(month);
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(name).toFile());

            SysFile row = new SysFile();
            row.setBizType(type);
            row.setOriginName(origin);
            row.setStoragePath("/uploads/" + type + "/" + month + "/" + name);
            row.setFileSize(file.getSize());
            row.setMimeType(file.getContentType());
            row.setUploaderId(UserContext.getOrNull() == null ? null : UserContext.userId());
            fileMapper.insert(row);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("fileId", row.getId());
            data.put("url", row.getStoragePath());
            data.put("originName", origin);
            data.put("size", file.getSize());
            return data;
        } catch (IOException e) {
            throw new BizException(500, "文件保存失败：" + e.getMessage());
        }
    }
}
