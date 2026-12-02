package com.hotel.loyalty.identity.service.impl;

import com.hotel.loyalty.identity.client.PointsAccountDTO;
import com.hotel.loyalty.identity.client.PointsClient;
import com.hotel.loyalty.identity.service.AccountService;
import com.hotel.loyalty.identity.service.UserService;
import com.hotel.loyalty.identity.vo.AccountVO;
import com.hotel.loyalty.identity.vo.MemberVO;
import com.hotel.loyalty.identity.vo.UserVO;
import org.springframework.stereotype.Service;

/**
 * Account views. The user data comes from this service's own table; the level and
 * balance come from points-service, which owns them.
 *
 * @since 2.1
 */
@Service
public class AccountServiceImpl implements AccountService {

    private final UserService userService;
    private final PointsClient pointsClient;

    public AccountServiceImpl(UserService userService, PointsClient pointsClient) {
        this.userService = userService;
        this.pointsClient = pointsClient;
    }

    @Override
    public AccountVO getAccount(String uid) {
        UserVO user = userService.getUser(uid);
        PointsAccountDTO points = pointsClient.getAccount(uid);
        AccountVO vo = new AccountVO();
        vo.setUid(user.getUid());
        vo.setName(user.getName());
        vo.setRole(user.getRole());
        vo.setRoleLabel(user.getRoleLabel());
        vo.setStatus(user.getStatus());
        vo.setStatusLabel(user.getStatusLabel());
        vo.setRegisterTime(user.getRegisterTime());
        vo.setLevelLabel(points.getLevelLabel());
        vo.setCurrentPoint(points.getCurrentPoint());
        return vo;
    }

    @Override
    public MemberVO verifyMember(String uid) {
        UserVO user = userService.getUser(uid);
        PointsAccountDTO points = pointsClient.getAccount(uid);
        MemberVO vo = new MemberVO();
        vo.setUid(user.getUid());
        vo.setName(user.getName());
        vo.setStatus(user.getStatus());
        vo.setLevel(points.getLevel());
        vo.setCurrentPoint(points.getCurrentPoint());
        return vo;
    }
}
