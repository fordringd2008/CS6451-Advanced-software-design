package com.hotel.loyalty.identity.controller;

import com.hotel.loyalty.identity.common.Result;
import com.hotel.loyalty.identity.service.AccountService;
import com.hotel.loyalty.identity.vo.AccountVO;
import com.hotel.loyalty.identity.vo.MemberVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * UC1 view account (guest) and UC5 step 1 verify member (manager).
 * Moved here from redemption-service and points-service: both use cases read the
 * user account first, so Service Cutter assigns them to Identity.
 *
 * @since 2.1
 */
@Tag(name = "Accounts", description = "Account details (UC1) and member verification (UC5 step 1)")
@RestController
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @Operation(summary = "UC1 — account details of the signed-in guest")
    @GetMapping("/api/guest/{uid}/account")
    public Result<AccountVO> account(@PathVariable String uid) {
        String caller = SecurityContextHolder.getContext().getAuthentication().getName();
        if (!uid.equals(caller)) {
            throw new AccessDeniedException("Not your resource");
        }
        return Result.success(accountService.getAccount(uid));
    }

    @Operation(summary = "UC5 step 1 — verify the member before adding points (manager)")
    @GetMapping("/api/admin/members/{uid}")
    public Result<MemberVO> verifyMember(@PathVariable String uid) {
        return Result.success(accountService.verifyMember(uid));
    }
}
