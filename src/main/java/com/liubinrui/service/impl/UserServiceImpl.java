package com.liubinrui.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.liubinrui.constant.CommonConstant;
import com.liubinrui.constant.UserConstant;
import com.liubinrui.exception.BusinessException;
import com.liubinrui.common.ErrorCode;
import com.liubinrui.exception.ThrowUtils;
import com.liubinrui.mapper.UserMapper;
import com.liubinrui.model.dto.user.UserQueryRequest;
import com.liubinrui.model.entity.User;
import com.liubinrui.enums.UserRoleEnum;
import com.liubinrui.model.vo.LoginUserVO;
import com.liubinrui.model.vo.UserVO;
import com.liubinrui.service.UserService;
import com.liubinrui.utils.SqlUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import static com.liubinrui.constant.UserConstant.USER_LOGIN_STATE;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        //检验非空
        if (StrUtil.hasBlank(userAccount, userPassword, checkPassword))
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        //检验长度
        if (userAccount.length() < 4)
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号过短");
        if (userPassword.length() < 8 || checkPassword.length() < 8)
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
        if (!userPassword.equals(checkPassword))
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        //检验是否重复
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        Long count = this.baseMapper.selectCount(queryWrapper);
        if (count > 0)
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复");
        //密码加密
        String encryPassword = getEncryptPassword(userPassword);
        //存入数据库
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryPassword);
        user.setUserName("无名");
        user.setUserRole(UserRoleEnum.USER.getValue());
        boolean result = this.save(user);
        if (!result)
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "系统失误");
        return user.getId();
    }

    @Override
    public String getEncryptPassword(String userPassword) {
        final String SALT = "liubinrui";
        return DigestUtils.md5DigestAsHex((SALT + userPassword).getBytes());
    }

    @Override
    public LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        //检验非空
        if (StrUtil.hasBlank(userAccount, userPassword))
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        //检验长度
        if (userAccount.length() < 4)
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号过短");
        if (userPassword.length() < 8)
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
        //密码加密
        String encryPassword = getEncryptPassword(userPassword);
        //检验是否存在
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        queryWrapper.eq("userPassword", encryPassword);
        User user = this.baseMapper.selectOne(queryWrapper);
        if (user == null) {
            log.info("error");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号不存在或密码错误");
        }
        //记录用户的登录态
        request.getSession().setAttribute(USER_LOGIN_STATE, user);
        return this.getLoginUserVO(user);
    }

    @Override
    public User getLoginUser(HttpServletRequest request) {
        //先判断是否已登录
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        User currentUser = (User) userObj;
        if (currentUser == null || currentUser.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        return currentUser;
    }

    @Override
    public LoginUserVO getLoginUserVO(User user) {
        if (user == null)
            return null;
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtils.copyProperties(user, loginUserVO);
        return loginUserVO;
    }

    @Override
    public boolean userLogout(HttpServletRequest request) {
        //先判断是否已登录
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        User currentUser = (User) userObj;
        if (currentUser == null || currentUser.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        request.getSession().removeAttribute(USER_LOGIN_STATE);
        return true;
    }

    @Override
    public UserVO getUserVO(User user) {
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR);
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        ThrowUtils.throwIf(userQueryRequest == null, ErrorCode.NOT_FOUND_ERROR);
        Long id = userQueryRequest.getId();
        String userName = userQueryRequest.getUserName();
        String userAccount = userQueryRequest.getUserAccount();
        String userProfile = userQueryRequest.getUserProfile();
        String userRole = userQueryRequest.getUserRole();
        String sortField = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();

        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(ObjUtil.isNotNull(id), "id", id);
        queryWrapper.eq(StrUtil.isNotBlank(userRole), "userRole", userRole);
        queryWrapper.like(StrUtil.isNotBlank(userAccount), "userAccount", userAccount);
        queryWrapper.like(StrUtil.isNotBlank(userName), "userName", userName);
        queryWrapper.like(StrUtil.isNotBlank(userProfile), "userProfile", userProfile);
        queryWrapper.orderBy(SqlUtils.validSortField(sortField),
                sortOrder.equals(CommonConstant.SORT_ORDER_ASC),
                sortField);
        //orderBy(boolean condition, boolean isAsc, R column)
        return queryWrapper;
    }

    @Override
    public List<UserVO> getUserVOList(List<User> userList) {
        if(CollUtil.isEmpty(userList))
        return new ArrayList<>();
        //.map(user -> this.getUserVO(user))  Collectors.toList() 是一个收集器，用于生成 ArrayList
        List<UserVO> userVoList = userList.stream().map(this::getUserVO).collect(Collectors.toList());
        return userVoList;
    }

    @Override
    public boolean isAdmin(User user) {
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR);
       return  user.getUserRole().equals(UserConstant.ADMIN_ROLE);
    }

//    public boolean addUserSignIn(long userId) {
//        LocalDate date = LocalDate.now();
//        String key = RedisConstant.getUserSignInRedisKey(date.getYear(), userId);
//        RBitSet signInBitSet = redissonClient.getBitSet(key);
//        // 获取当前日期是一年中的第几天，作为偏移量（从 1 开始计数）
//        int offset = date.getDayOfYear();
//        // 检查当天是否已经签到
//        if (!signInBitSet.get(offset)) {
//            // 如果当天还未签到,则设置  boolean set(long var1, boolean var3);
//            return signInBitSet.set(offset, true);
//        }
//        // 当天已签到
//        return true;
//    }

//    @Override
//    public List<Integer> getUserSignInRecord(long userId, Integer year) {
//        if (year == null) {
//            LocalDate date = LocalDate.now();
//            year = date.getYear();
//        }
//        String key = RedisConstant.getUserSignInRedisKey(year, userId);
//        RBitSet signInBitSet = redissonClient.getBitSet(key);
//        // 加载 BitSet 到内存中，避免后续读取时发送多次请求
//        BitSet bitSet = signInBitSet.asBitSet();
//        // 统计签到的日期
//        List<Integer> dayList = new ArrayList<>();
//        // 从索引 0 开始查找下一个被设置为 1 的位
//        int index = bitSet.nextSetBit(0);
//        while (index >= 0) {
//            dayList.add(index);
//            // 查找下一个被设置为 1 的位
//            index = bitSet.nextSetBit(index + 1);
//        }
//        return dayList;
//    }


}
