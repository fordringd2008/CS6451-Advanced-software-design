package com.hotel.loyalty.identity.mapper;

import com.hotel.loyalty.identity.domain.UserDO;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice tests for {@link UserMapper} on an in-memory H2 (ported from the monolith's UserMapperTest; the
 * points columns moved to points-service, so the balance CAS tests live in PointsMapperTest).
 */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:identity-mapper-test;DB_CLOSE_DELAY=-1")
class UserMapperTest {

    @Autowired
    private UserMapper userMapper;

    @Test
    void testSelectByUid_whenUserExists_shouldReturnWithHashedPassword() {
        UserDO user = userMapper.selectByUid("guest");

        assertThat(user).isNotNull();
        assertThat(user.getName()).isEqualTo("alice");
        assertThat(user.getRole()).isZero();
        assertThat(user.getPassword()).startsWith("$2a$");
    }

    @Test
    void testSelectByUid_whenUserNotExists_shouldReturnNull() {
        assertThat(userMapper.selectByUid("nobody")).isNull();
    }

    @Test
    void testSelectAll_shouldReturnSeedUsersInOrder() {
        assertThat(userMapper.selectAll()).extracting(UserDO::getUid).containsExactly("admin", "guest");
    }

    @Test
    void testUpdateStatus_shouldPersistNewStatus() {
        assertThat(userMapper.updateStatus("guest", 1, LocalDateTime.now())).isEqualTo(1);
        assertThat(userMapper.selectByUid("guest").getStatus()).isEqualTo(1);
    }
}
