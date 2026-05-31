package com.yupi.springbootinit.model.dto.user;

import com.yupi.springbootinit.model.vo.LoginUserVO;
import lombok.Data;

/**
 * 用户登录响应
 *
 * @author cxw
 */
@Data
public class UserLoginResponse {
    
    /**
     * 用户信息
     */
    private LoginUserVO user;
    
    /**
     * JWT token
     */
    private String token;
    
    /**
     * token过期时间（时间戳）
     */
    private Long expireTime;
    
    public UserLoginResponse(LoginUserVO user, String token, Long expireTime) {
        this.user = user;
        this.token = token;
        this.expireTime = expireTime;
    }
}