package com.hotel.loyalty.identity.service;

import com.hotel.loyalty.identity.vo.UserVO;

import java.util.List;

/**
 * Read access to user accounts for other services and for managers.
 *
 * @since 2.0
 */
public interface UserService {

    UserVO getUser(String uid);

    List<UserVO> listUsers();
}
