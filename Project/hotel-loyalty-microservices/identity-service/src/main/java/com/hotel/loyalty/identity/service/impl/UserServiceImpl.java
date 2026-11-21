package com.hotel.loyalty.identity.service.impl;

import com.hotel.loyalty.identity.domain.UserDO;
import com.hotel.loyalty.identity.enums.UserRoleEnum;
import com.hotel.loyalty.identity.enums.UserStatusEnum;
import com.hotel.loyalty.identity.mapper.UserMapper;
import com.hotel.loyalty.identity.service.UserService;
import com.hotel.loyalty.identity.vo.UserVO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * User account queries.
 *
 * @since 2.0
 */
@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;

    public UserServiceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public UserVO getUser(String uid) {
        UserDO user = userMapper.selectByUid(uid);
        if (user == null) {
            throw new IllegalArgumentException("user not found: " + uid);
        }
        return toVO(user);
    }

    @Override
    public List<UserVO> listUsers() {
        return userMapper.selectAll().stream().map(this::toVO).toList();
    }

    private UserVO toVO(UserDO user) {
        UserVO vo = new UserVO();
        vo.setUid(user.getUid());
        vo.setName(user.getName());
        vo.setRole(user.getRole());
        UserRoleEnum role = UserRoleEnum.fromCode(user.getRole());
        vo.setRoleLabel(role != null ? role.getDescription() : "Unknown");
        vo.setStatus(user.getStatus());
        UserStatusEnum status = UserStatusEnum.fromCode(user.getStatus());
        vo.setStatusLabel(status != null ? status.getDescription() : "Unknown");
        vo.setRegisterTime(user.getRegisterTime());
        return vo;
    }
}
