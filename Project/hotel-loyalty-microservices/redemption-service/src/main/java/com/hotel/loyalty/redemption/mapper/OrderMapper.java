package com.hotel.loyalty.redemption.mapper;

import com.hotel.loyalty.redemption.domain.OrderDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data access for table "order".
 *
 * @since 2.0
 */
@Mapper
public interface OrderMapper {

    String COLS = "id, oid, uid, pid, product_name, pmid, points_used, cash_used, voucher_used, "
            + "status, gmt_create, gmt_modified ";

    @Insert("INSERT INTO \"order\" (oid, uid, pid, product_name, pmid, points_used, cash_used, voucher_used, "
            + "status, gmt_create, gmt_modified) "
            + "VALUES (#{oid}, #{uid}, #{pid}, #{productName}, #{pmid}, #{pointsUsed}, #{cashUsed}, #{voucherUsed}, "
            + "#{status}, #{gmtCreate}, #{gmtModified})")
    int insert(OrderDO order);

    @Select("SELECT " + COLS + "FROM \"order\" WHERE oid = #{oid}")
    OrderDO selectByOid(@Param("oid") String oid);

    @Select("SELECT " + COLS + "FROM \"order\" WHERE uid = #{uid} ORDER BY gmt_create DESC")
    List<OrderDO> selectByUid(@Param("uid") String uid);

    /** Pending (1) or paid (2) orders for a product — asked by catalog-service before a delete. */
    @Select("SELECT COUNT(*) FROM \"order\" WHERE pid = #{pid} AND status IN (1, 2)")
    int countActiveByPid(@Param("pid") String pid);

    @Update("UPDATE \"order\" SET status = #{newStatus}, gmt_modified = #{gmtModified} "
            + "WHERE oid = #{oid} AND status = #{expectedOldStatus}")
    int compareAndUpdateStatus(@Param("oid") String oid,
                               @Param("expectedOldStatus") Integer expectedOldStatus,
                               @Param("newStatus") Integer newStatus,
                               @Param("gmtModified") LocalDateTime gmtModified);
}
