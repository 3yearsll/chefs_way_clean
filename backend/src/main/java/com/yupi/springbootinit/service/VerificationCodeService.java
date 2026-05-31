package com.yupi.springbootinit.service;

/**
 * 验证码服务接口
 */
public interface VerificationCodeService {

    /**
     * 生成并发送验证码
     *
     * @param email 邮箱地址
     * @return 是否发送成功
     */
    boolean generateAndSendCode(String email);

    /**
     * 验证验证码是否正确
     *
     * @param email 邮箱地址
     * @param code 验证码
     * @return 是否验证通过
     */
    boolean validateCode(String email, String code);

    /**
     * 检查是否可以发送验证码（速率限制）
     *
     * @param email 邮箱地址
     * @return 是否可以发送
     */
    boolean canSendCode(String email);

    /**
     * 获取距离下次可以发送验证码的剩余秒数
     *
     * @param email 邮箱地址
     * @return 剩余秒数，0表示可以立即发送
     */
    long getSecondsUntilNextSend(String email);
}
