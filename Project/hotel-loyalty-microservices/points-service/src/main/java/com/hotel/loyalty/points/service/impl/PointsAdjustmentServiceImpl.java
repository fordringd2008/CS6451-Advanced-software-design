package com.hotel.loyalty.points.service.impl;

import com.hotel.loyalty.points.client.IdentityClient;
import com.hotel.loyalty.points.client.IdentityUserDTO;
import com.hotel.loyalty.points.domain.PointsAccountDO;
import com.hotel.loyalty.points.dto.PointsAdjustmentDTO;
import com.hotel.loyalty.points.enums.UserStatusEnum;
import com.hotel.loyalty.points.mapper.PointsAccountMapper;
import com.hotel.loyalty.points.messaging.PointsAdjustmentProducer;
import com.hotel.loyalty.points.service.PointsAdjustmentService;
import com.hotel.loyalty.points.vo.UserPointsVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * UC5 Manually Add Points.
 * <p>
 * Synchronous part (this class): read the user's status from identity-service
 * (it no longer lives in this database) → enqueue. Asynchronous part
 * ({@code PointsAdjustmentConsumer}): credit points + record the transaction.
 *
 * @since 2.0
 */
@Service
public class PointsAdjustmentServiceImpl implements PointsAdjustmentService {

    private static final Logger log = LoggerFactory.getLogger(PointsAdjustmentServiceImpl.class);

    private final IdentityClient identityClient;
    private final PointsAccountMapper accountMapper;
    private final PointsAdjustmentProducer producer;

    public PointsAdjustmentServiceImpl(IdentityClient identityClient, PointsAccountMapper accountMapper,
                                       PointsAdjustmentProducer producer) {
        this.identityClient = identityClient;
        this.accountMapper = accountMapper;
        this.producer = producer;
    }

    @Override
    public UserPointsVO getUserByUid(String uid) {
        IdentityUserDTO user = identityClient.getUser(uid);
        PointsAccountDO account = findAccount(uid);
        UserPointsVO vo = new UserPointsVO();
        vo.setUid(user.getUid());
        vo.setName(user.getName());
        vo.setStatus(user.getStatus());
        vo.setLevel(account.getLevel());
        vo.setCurrentPoint(account.getCurrentPoint());
        return vo;
    }

    @Override
    public String adjustPoints(PointsAdjustmentDTO dto) {
        IdentityUserDTO user = identityClient.getUser(dto.getUid());
        UserStatusEnum status = UserStatusEnum.fromCode(user.getStatus());
        if (status != UserStatusEnum.NORMAL) {
            throw new IllegalStateException("cannot adjust points for user " + dto.getUid()
                    + ": account status is " + (status != null ? status.getDescription() : "unknown"));
        }
        findAccount(dto.getUid());

        producer.send(dto.getUid(), dto.getPoints(), "EARN", null);
        log.info("points adjustment enqueued: uid={}, points={}, reason={}",
                dto.getUid(), dto.getPoints(),
                (dto.getReason() == null || dto.getReason().isBlank()) ? "(none)" : dto.getReason());
        return "Accepted, entered processing queue";
    }

    private PointsAccountDO findAccount(String uid) {
        PointsAccountDO account = accountMapper.selectByUid(uid);
        if (account == null) {
            throw new IllegalArgumentException("points account not found: " + uid);
        }
        return account;
    }
}
