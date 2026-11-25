package com.ski.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 上传目录解析。
 *
 * <p>application.yml 里配的是相对路径 {@code ../uploads}，它依赖启动时的工作目录：
 * 从 {@code backend/} 启动（{@code java -jar target/show-ticket.jar}）指向项目根 uploads；
 * 若从项目根启动（{@code java -jar backend/target/show-ticket.jar}），
 * {@code ../uploads} 会跑到上一层目录去，导致种子图与头像全部 404。
 *
 * <p>这里按「配置值 → ./uploads → ../uploads → ../../uploads」的顺序取第一个真实存在的目录，
 * 两种启动方式都能落到项目根的 uploads，避免演示环境因启动目录不同而破图。
 */
public final class UploadPaths {

    private UploadPaths() {
    }

    public static Path resolve(String configured) {
        String[] candidates = {
                configured,
                "./uploads",
                "../uploads",
                "../../uploads"
        };
        for (String c : candidates) {
            if (c == null || c.isBlank()) {
                continue;
            }
            Path p = Paths.get(c).toAbsolutePath().normalize();
            if (Files.isDirectory(p)) {
                return p;
            }
        }
        // 都不存在时回落到配置值，交给调用方按需创建（上传场景）
        return Paths.get(configured == null || configured.isBlank() ? "./uploads" : configured)
                .toAbsolutePath().normalize();
    }
}
