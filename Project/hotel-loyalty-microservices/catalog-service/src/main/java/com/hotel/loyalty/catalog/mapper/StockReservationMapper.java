package com.hotel.loyalty.catalog.mapper;

import com.hotel.loyalty.catalog.domain.StockReservationDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * Data access for table stock_reservation.
 *
 * @since 2.0
 */
@Mapper
public interface StockReservationMapper {

    @Select("SELECT id, oid, pid, quantity, status, gmt_create, gmt_modified "
            + "FROM stock_reservation WHERE oid = #{oid}")
    StockReservationDO selectByOid(@Param("oid") String oid);

    @Insert("INSERT INTO stock_reservation (oid, pid, quantity, status, gmt_create, gmt_modified) "
            + "VALUES (#{oid}, #{pid}, #{quantity}, #{status}, #{gmtCreate}, #{gmtModified})")
    int insert(StockReservationDO reservation);

    /** RESERVED → RELEASED; 0 rows means it was already released. */
    @Update("UPDATE stock_reservation SET status = 'RELEASED', gmt_modified = #{gmtModified} "
            + "WHERE oid = #{oid} AND status = 'RESERVED'")
    int markReleased(@Param("oid") String oid, @Param("gmtModified") LocalDateTime gmtModified);
}
