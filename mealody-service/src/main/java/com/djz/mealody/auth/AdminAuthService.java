package com.djz.mealody.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.djz.mealody.admin.entity.AdminUser;
import com.djz.mealody.admin.mapper.AdminUserMapper;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

/**
 * 后台登录（09 §5.2）：BCrypt 校验 + Redis Session，TTL 12 小时。
 * Redis 键约定见 03 §6.4：mealody:admin:session:{id}，值为登录名。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    public static final Duration SESSION_TTL = Duration.ofHours(12);

    private final AdminUserMapper adminUserMapper;
    private final StringRedisTemplate redis;
    private final BCryptPasswordEncoder passwordEncoder;

    /** 校验通过返回 Session id；失败统一 401，不区分"用户不存在"和"密码错" */
    public String login(String username, String password) {
        AdminUser user = adminUserMapper.selectOne(
                new LambdaQueryWrapper<AdminUser>().eq(AdminUser::getUsername, username));
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            log.warn("后台登录失败：username={}", username);
            throw new BizException(ErrorCode.UNAUTHORIZED, "账号或密码错误");
        }
        String sid = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set(sessionKey(sid), user.getUsername(), SESSION_TTL);
        log.info("后台登录成功：username={}，Session 已写入 Redis（TTL 12h）", user.getUsername());
        return sid;
    }

    /** 退出即删键；键不存在也不报错（幂等） */
    public void logout(String sid) {
        if (sid != null && !sid.isBlank()) {
            redis.delete(sessionKey(sid));
            log.info("后台退出登录：Session 已删除，sid={}...", sid.substring(0, Math.min(8, sid.length())));
        }
    }

    public static String sessionKey(String sid) {
        return "mealody:admin:session:" + sid;
    }
}
