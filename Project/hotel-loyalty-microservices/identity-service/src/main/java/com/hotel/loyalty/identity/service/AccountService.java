package com.hotel.loyalty.identity.service;

import com.hotel.loyalty.identity.vo.AccountVO;
import com.hotel.loyalty.identity.vo.MemberVO;

/**
 * Use cases that read the user account first (Service Cutter assigns them to Identity):
 * UC1 view account details and UC5 step 1 verify member.
 *
 * @since 2.1
 */
public interface AccountService {

    /**
     * UC1: account details of a guest, with level and balance from points-service.
     *
     * @param uid user business key
     * @return account details
     * @throws IllegalArgumentException if the user does not exist
     */
    AccountVO getAccount(String uid);

    /**
     * UC5 step 1: look up the member a manager wants to add points to.
     *
     * @param uid user business key
     * @return member summary (no password)
     * @throws IllegalArgumentException if the user does not exist
     */
    MemberVO verifyMember(String uid);
}
