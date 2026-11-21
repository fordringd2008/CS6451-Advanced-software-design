package com.hotel.loyalty.catalog.mapper;

import com.hotel.loyalty.catalog.domain.ProductDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data access for table product (same statements as the monolith, plus restoreStock
 * for the saga compensation).
 *
 * @since 2.0
 */
@Mapper
public interface ProductMapper {

    String COLS = "id, pid, name, image_url, total_points_required, min_points_required, "
            + "total_stock, remaining_stock, gmt_create, gmt_modified ";

    @Select("SELECT " + COLS + "FROM product WHERE pid = #{pid}")
    ProductDO selectByPid(@Param("pid") String pid);

    @Select("SELECT " + COLS + "FROM product ORDER BY id")
    List<ProductDO> selectAll();

    @Select("SELECT " + COLS + "FROM product WHERE remaining_stock > 0 ORDER BY id")
    List<ProductDO> selectAvailable();

    @Insert("INSERT INTO product (pid, name, image_url, total_points_required, min_points_required, "
            + "total_stock, remaining_stock, gmt_create, gmt_modified) "
            + "VALUES (#{pid}, #{name}, #{imageUrl}, #{totalPointsRequired}, #{minPointsRequired}, "
            + "#{totalStock}, #{remainingStock}, #{gmtCreate}, #{gmtModified})")
    int insert(ProductDO product);

    @Update("UPDATE product SET name = #{name}, image_url = #{imageUrl}, "
            + "total_points_required = #{totalPointsRequired}, min_points_required = #{minPointsRequired}, "
            + "total_stock = #{totalStock}, remaining_stock = #{remainingStock}, "
            + "gmt_modified = #{gmtModified} WHERE pid = #{pid}")
    int updateByPid(ProductDO product);

    /** Conditional deduct: 0 rows means not enough stock (concurrency guard). */
    @Update("UPDATE product SET remaining_stock = remaining_stock - #{quantity}, gmt_modified = #{gmtModified} "
            + "WHERE pid = #{pid} AND remaining_stock >= #{quantity}")
    int deductStock(@Param("pid") String pid,
                    @Param("quantity") Integer quantity,
                    @Param("gmtModified") LocalDateTime gmtModified);

    /** Gives stock back (saga compensation), never above total_stock. */
    @Update("UPDATE product SET remaining_stock = LEAST(total_stock, remaining_stock + #{quantity}), "
            + "gmt_modified = #{gmtModified} WHERE pid = #{pid}")
    int restoreStock(@Param("pid") String pid,
                     @Param("quantity") Integer quantity,
                     @Param("gmtModified") LocalDateTime gmtModified);

    @Delete("DELETE FROM product WHERE pid = #{pid}")
    int deleteByPid(@Param("pid") String pid);
}
