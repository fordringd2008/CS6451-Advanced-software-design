package com.hotel.loyalty.identity.mapper;

import com.hotel.loyalty.identity.domain.UserDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * Data access for table "user" (credentials and account status only).
 *
 * @since 2.0
 */
@Mapper
public interface UserMapper {

    String COLS = "id, uid, name, password, status, role, register_time, gmt_create, gmt_modified ";

    @Select("SELECT " + COLS + "FROM \"user\" WHERE uid = #{uid}")
    UserDO selectByUid(@Param("uid") String uid);

    @Select("SELECT " + COLS + "FROM \"user\" ORDER BY id")
    List<UserDO> selectAll();

    @Update("UPDATE \"user\" SET status = #{status}, gmt_modified = #{gmtModified} WHERE uid = #{uid}")
    int updateStatus(@Param("uid") String uid,
                     @Param("status") Integer status,
                     @Param("gmtModified") java.time.LocalDateTime gmtModified);
}
