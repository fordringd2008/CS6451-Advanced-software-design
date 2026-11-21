package com.hotel.loyalty.points.mapper;

import com.hotel.loyalty.points.domain.PointsAccountDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * Data access for table points_account.
 *
 * @since 2.0
 */
@Mapper
public interface PointsAccountMapper {

    @Select("SELECT id, uid, level, current_point, gmt_create, gmt_modified "
            + "FROM points_account WHERE uid = #{uid}")
    PointsAccountDO selectByUid(@Param("uid") String uid);

    /**
     * Optimistic update (compare-and-set), as in the monolith.
     *
     * @return 1 if the balance was still {@code expectedOldPoint}, else 0
     */
    @Update("UPDATE points_account SET current_point = #{newPoint}, gmt_modified = #{gmtModified} "
            + "WHERE uid = #{uid} AND current_point = #{expectedOldPoint}")
    int compareAndUpdatePoint(@Param("uid") String uid,
                              @Param("expectedOldPoint") Integer expectedOldPoint,
                              @Param("newPoint") Integer newPoint,
                              @Param("gmtModified") java.time.LocalDateTime gmtModified);
}
