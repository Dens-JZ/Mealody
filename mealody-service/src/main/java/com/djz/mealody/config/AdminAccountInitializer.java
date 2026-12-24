package com.djz.mealody.config;

import com.djz.mealody.admin.entity.AdminUser;
import com.djz.mealody.admin.mapper.AdminUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 首次部署写入后台初始账号（03 §6.3）：
 * 账号密码只从环境变量 ADMIN_USERNAME / ADMIN_PASSWORD 读，明文不进仓库。
 * 表里已有账号则跳过（改密走后续功能，不在这里覆盖）。
 * 数据库暂不可用时打错误日志并继续启动（测试环境不依赖本机库，生产首查登录接口会明显报错）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAccountInitializer implements ApplicationRunner {

    private final AdminUserMapper adminUserMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final Environment env;

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (adminUserMapper.selectCount(null) > 0) {
                return;
            }
            String username = env.getProperty("ADMIN_USERNAME");
            String password = env.getProperty("ADMIN_PASSWORD");
            if (username == null || username.isBlank() || password == null || password.isBlank()) {
                log.warn("admin_user 表为空，且未配置 ADMIN_USERNAME / ADMIN_PASSWORD 环境变量，跳过初始账号写入");
                return;
            }
            AdminUser user = new AdminUser();
            user.setUsername(username.trim());
            user.setPasswordHash(passwordEncoder.encode(password));
            adminUserMapper.insert(user);
            log.info("已写入后台初始账号：{}", username.trim());
        } catch (Exception e) {
            log.error("后台初始账号检查/写入失败（数据库不可用？）：{}", e.getMessage());
        }
    }
}
