package com.yupi.springbootinit.model.dto.user;

import java.io.Serializable;
import lombok.Data;

/**
 * 用户重置密码请求体
 *
 * @author <a href="https://github.com/liyupi">程序员鱼皮</a>
 * @from <a href="https://yupi.icu">编程导航知识星球</a>
 */
@Data
public class UserResetPasswordRequest implements Serializable {

    private static final long serialVersionUID = 3191241716373120794L;

    /**
     * 邮箱（也是用户账号）
     */
    private String email;

    /**
     * 新密码
     */
    private String newPassword;

    /**
     * 确认新密码
     */
    private String checkPassword;

    /**
     * 邮箱验证码
     */
    private String verificationCode;
}
