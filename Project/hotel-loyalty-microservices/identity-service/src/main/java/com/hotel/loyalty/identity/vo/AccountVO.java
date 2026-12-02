package com.hotel.loyalty.identity.vo;

import com.hotel.loyalty.identity.common.DateTimeDisplayFormatter;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Account details page payload (UC1 view account). Account data is owned here;
 * level and balance are read from points-service.
 *
 * @since 2.1
 */
@Data
public class AccountVO {

    /** Business key — unique user identifier. */
    private String uid;

    /** User display name. */
    private String name;

    /** User role code: 0 Guest, 1 Manager. */
    private Integer role;

    /** Role display label (GUI: "Guest"). */
    private String roleLabel;

    /** Account status code: 0 Normal, 1 Inactive, 2 Forbidden. */
    private Integer status;

    /** Status display label (GUI: "Normal"). */
    private String statusLabel;

    /** Membership level label (GUI: "L2"), from points-service. */
    private String levelLabel;

    /** Current points balance, from points-service. */
    private Integer currentPoint;

    /** Registration time. */
    private LocalDateTime registerTime;

    public String getRegisterTimeDisplay() {
        return DateTimeDisplayFormatter.format(registerTime);
    }
}
