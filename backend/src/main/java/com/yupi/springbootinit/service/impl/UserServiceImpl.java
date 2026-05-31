package com.yupi.springbootinit.service.impl;

import static com.yupi.springbootinit.constant.UserConstant.USER_LOGIN_STATE;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.constant.CommonConstant;
import com.yupi.springbootinit.constant.UserConstant;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.mapper.UserMapper;
import com.yupi.springbootinit.model.dto.user.UserQueryRequest;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.enums.UserRoleEnum;
import com.yupi.springbootinit.model.vo.LoginUserVO;
import com.yupi.springbootinit.model.vo.UserVO;
import com.yupi.springbootinit.service.UserService;
import com.yupi.springbootinit.service.UserCacheService;
import com.yupi.springbootinit.utils.SqlUtils;
import com.yupi.springbootinit.utils.JwtUtils;
import com.yupi.springbootinit.interceptor.JwtAuthInterceptor;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import jakarta.annotation.Resource;

/**
 * 用户服务实现
 *
 * @author <a href="https://github.com/liyupi">程序员鱼皮</a>
 * @from <a href="https://yupi.icu">编程导航知识星球</a>
 */
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    /**
     * 盐值，混淆密码
     */
    public static final String SALT = "yupi";

    @Resource
    private UserCacheService userCacheService;

    @Resource
    private JwtUtils jwtUtils;

    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        // 1. 校验
        if (StringUtils.isAnyBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号过短");
        }
        // 密码长度为6-15位
        if (userPassword.length() < 6 || userPassword.length() > 15) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码长度必须为6-15位");
        }
        if (checkPassword.length() < 6 || checkPassword.length() > 15) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码长度必须为6-15位");
        }
        // 密码只能包含数字、字母
        if (!userPassword.matches("^[a-zA-Z0-9]+$")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码只能包含数字和字母");
        }
        // 密码和校验密码相同
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }
        synchronized (userAccount.intern()) {
            // 账户不能重复
            QueryWrapper<User> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("userAccount", userAccount);
            long count = this.baseMapper.selectCount(queryWrapper);
            if (count > 0) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复");
            }
            // 2. 加密
            String encryptPassword = DigestUtils.md5DigestAsHex((SALT + userPassword).getBytes());
            // 3. 插入数据
            User user = new User();
            user.setUserAccount(userAccount);
            user.setUserPassword(encryptPassword);
            boolean saveResult = this.save(user);
            if (!saveResult) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "注册失败，数据库错误");
            }
            return user.getId();
        }
    }

    @Override
    public boolean resetPassword(String email, String newPassword, String checkPassword) {
        // 1. 校验参数
        if (StringUtils.isAnyBlank(email, newPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        
        // 验证邮箱格式
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "邮箱格式不正确");
        }
        
        // 密码长度为6-15位
        if (newPassword.length() < 6 || newPassword.length() > 15) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码长度必须为6-15位");
        }
        if (checkPassword.length() < 6 || checkPassword.length() > 15) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码长度必须为6-15位");
        }
        
        // 密码只能包含数字、字母
        if (!newPassword.matches("^[a-zA-Z0-9]+$")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码只能包含数字和字母");
        }
        
        // 密码和校验密码相同
        if (!newPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }
        
        // 2. 查询用户是否存在
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", email);
        User user = this.baseMapper.selectOne(queryWrapper);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "该邮箱未注册");
        }
        
        // 3. 加密新密码
        String encryptPassword = DigestUtils.md5DigestAsHex((SALT + newPassword).getBytes());
        
        // 4. 更新密码
        user.setUserPassword(encryptPassword);
        boolean updateResult = this.updateById(user);
        if (!updateResult) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "密码重置失败，数据库错误");
        }
        
        return true;
    }

    @Override
    public LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        // 1. 校验
        if (StringUtils.isAnyBlank(userAccount, userPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号错误");
        }
        // 密码长度为6-15位
        if (userPassword.length() < 6 || userPassword.length() > 15) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码错误");
        }
        // 2. 加密
        String encryptPassword = DigestUtils.md5DigestAsHex((SALT + userPassword).getBytes());
        // 查询用户是否存在
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        queryWrapper.eq("userPassword", encryptPassword);
        User user = this.baseMapper.selectOne(queryWrapper);
        // 用户不存在
        if (user == null) {
            log.info("user login failed, userAccount cannot match userPassword");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在或密码错误");
        }
        
        // 检查用户是否被封禁
        if (UserRoleEnum.BAN.getValue().equals(user.getUserRole())) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "该用户已被封，禁止登录");
        }
        
        // 3. 生成JWT token
        String token = jwtUtils.generateToken(user.getId());
        
        // 4. 缓存用户登录信息（Redis + Caffeine）
        userCacheService.cacheUserLogin(user, token);
        
        // 5. 设置响应头返回token（可选，也可以通过响应体返回）
        // response.setHeader("Authorization", "Bearer " + token);
        
        // 6. 为了兼容现有代码，仍然设置session（后续可以移除）
        request.getSession().setAttribute(USER_LOGIN_STATE, user);
        
        LoginUserVO loginUserVO = this.getLoginUserVO(user);
        // 将token添加到返回对象中
        loginUserVO.setToken(token);

        return loginUserVO;
    }

    /**
     * 获取当前登录用户
     * 优先从JWT拦截器设置的请求属性获取，其次从缓存获取
     *
     * @param request
     * @return
     */
    @Override
    public User getLoginUser(HttpServletRequest request) {
        // 1. 优先从JWT拦截器设置的请求属性获取
        User currentUser = (User) request.getAttribute(JwtAuthInterceptor.CURRENT_USER_KEY);
        if (currentUser != null) {
            return currentUser;
        }
        
        // 2. 兼容原有Session方式（逐步废弃）
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        currentUser = (User) userObj;
        if (currentUser != null && currentUser.getId() != null) {
            // 尝试从缓存获取最新用户信息
            User cachedUser = userCacheService.getUserFromCache(currentUser.getId());
            if (cachedUser != null) {
                return cachedUser;
            }
            
            // 缓存未命中，从数据库查询并更新缓存
            long userId = currentUser.getId();
            currentUser = this.getById(userId);
            if (currentUser != null) {
                userCacheService.refreshUserCache(currentUser);
                return currentUser;
            }
        }
        
        throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
    }

    /**
     * 获取当前登录用户（允许未登录）
     *
     * @param request
     * @return
     */
    @Override
    public User getLoginUserPermitNull(HttpServletRequest request) {
        try {
            return getLoginUser(request);
        } catch (BusinessException e) {
            if (ErrorCode.NOT_LOGIN_ERROR.equals(e.getCode())) {
                return null;
            }
            throw e;
        }
    }

    /**
     * 是否为管理员
     *
     * @param request
     * @return
     */
    @Override
    public boolean isAdmin(HttpServletRequest request) {
        // 仅管理员可查询
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        User user = (User) userObj;
        return isAdmin(user);
    }

    @Override
    public boolean isAdmin(User user) {
        return user != null && UserRoleEnum.ADMIN.getValue().equals(user.getUserRole());
    }

    /**
     * 用户注销
     *
     * @param request
     */
    @Override
    public boolean userLogout(HttpServletRequest request) {
        // 获取当前用户
        User currentUser = getLoginUserPermitNull(request);
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未登录");
        }
        
        // 清除缓存
        userCacheService.userLogout(currentUser.getId());
        
        // 移除Session登录态（兼容）
        request.getSession().removeAttribute(USER_LOGIN_STATE);
        
        return true;
    }

    @Override
    public LoginUserVO getLoginUserVO(User user) {
        if (user == null) {
            return null;
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtils.copyProperties(user, loginUserVO);
        return loginUserVO;
    }

    @Override
    public UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public List<UserVO> getUserVO(List<User> userList) {
        if (CollUtil.isEmpty(userList)) {
            return new ArrayList<>();
        }
        return userList.stream().map(this::getUserVO).collect(Collectors.toList());
    }

    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        if (userQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = userQueryRequest.getId();
        String unionId = userQueryRequest.getUnionId();
        String mpOpenId = userQueryRequest.getMpOpenId();
        String userName = userQueryRequest.getUserName();
        String userProfile = userQueryRequest.getUserProfile();
        String userRole = userQueryRequest.getUserRole();
        String sortField = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(id != null, "id", id);
        queryWrapper.eq(StringUtils.isNotBlank(unionId), "unionId", unionId);
        queryWrapper.eq(StringUtils.isNotBlank(mpOpenId), "mpOpenId", mpOpenId);
        queryWrapper.eq(StringUtils.isNotBlank(userRole), "userRole", userRole);
        queryWrapper.like(StringUtils.isNotBlank(userProfile), "userProfile", userProfile);
        queryWrapper.like(StringUtils.isNotBlank(userName), "userName", userName);
        queryWrapper.orderBy(SqlUtils.validSortField(sortField), sortOrder.equals(CommonConstant.SORT_ORDER_ASC),
                sortField);
        return queryWrapper;
    }

    @Override
    public void checkUser(User user){
        //get current user

        //check auth
        //login or not
        ThrowUtils.throwIf(ObjUtil.isNull(user),ErrorCode.NOT_LOGIN_ERROR);
        //banned or not
        ThrowUtils.throwIf(UserConstant.BAN_ROLE.equals(user.getUserRole()),ErrorCode.NO_AUTH_ERROR,"账户已被封禁");
    }

}
