package com.ski;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 滑雪场雪票与装备租赁系统启动类。
 * 端口 8081（通道 2），数据库 new_056。
 */
@SpringBootApplication
@MapperScan("com.ski.mapper")
public class TicketingApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicketingApplication.class, args);
    }

    /** 全局时间格式化入口，接口层统一复用（需求：全局时间格式化函数） */
    @Bean("dateTimeFormatter")
    public DateTimeFormatter dateTimeFormatter() {
        return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    }

    /** 演示用辅助方法：格式化当前时间，日志与响应里统一调用 */
    public static String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
