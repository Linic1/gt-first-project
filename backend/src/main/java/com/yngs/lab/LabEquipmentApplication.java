package com.yngs.lab;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 实验室设备管理系统启动类。
 */
@SpringBootApplication
@EnableScheduling // 逾期借用定时扫描等定时任务
@MapperScan("com.yngs.lab.mapper")
public class LabEquipmentApplication {

    public static void main(String[] args) {
        SpringApplication.run(LabEquipmentApplication.class, args);
    }
}
