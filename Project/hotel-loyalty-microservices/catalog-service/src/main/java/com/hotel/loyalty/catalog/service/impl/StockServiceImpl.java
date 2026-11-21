package com.hotel.loyalty.catalog.service.impl;

import com.hotel.loyalty.catalog.domain.StockReservationDO;
import com.hotel.loyalty.catalog.mapper.ProductMapper;
import com.hotel.loyalty.catalog.mapper.StockReservationMapper;
import com.hotel.loyalty.catalog.service.StockService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Stock reservation: the product update and the reservation row change in one
 * local transaction, so a retried or compensated call never double-counts.
 *
 * @since 2.0
 */
@Service
public class StockServiceImpl implements StockService {

    private static final Logger log = LoggerFactory.getLogger(StockServiceImpl.class);

    private final ProductMapper productMapper;
    private final StockReservationMapper reservationMapper;

    public StockServiceImpl(ProductMapper productMapper, StockReservationMapper reservationMapper) {
        this.productMapper = productMapper;
        this.reservationMapper = reservationMapper;
    }

    @Transactional
    @Override
    public void reserve(String pid, String oid, int quantity) {
        StockReservationDO existing = reservationMapper.selectByOid(oid);
        if (existing != null) {
            if (StockReservationDO.RESERVED.equals(existing.getStatus())) {
                log.info("stock already reserved for order {}, skipping", oid);
                return;
            }
            throw new IllegalStateException("stock for order " + oid + " was already released");
        }
        if (productMapper.selectByPid(pid) == null) {
            throw new IllegalArgumentException("product not found: " + pid);
        }
        LocalDateTime now = LocalDateTime.now();
        if (productMapper.deductStock(pid, quantity, now) != 1) {
            throw new IllegalStateException("product is out of stock: " + pid);
        }
        StockReservationDO reservation = new StockReservationDO();
        reservation.setOid(oid);
        reservation.setPid(pid);
        reservation.setQuantity(quantity);
        reservation.setStatus(StockReservationDO.RESERVED);
        reservation.setGmtCreate(now);
        reservation.setGmtModified(now);
        reservationMapper.insert(reservation);
    }

    @Transactional
    @Override
    public void release(String oid) {
        StockReservationDO reservation = reservationMapper.selectByOid(oid);
        if (reservation == null) {
            log.info("no stock reserved for order {}, nothing to release", oid);
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        if (reservationMapper.markReleased(oid, now) == 1) {
            productMapper.restoreStock(reservation.getPid(), reservation.getQuantity(), now);
            log.info("released {} x {} for order {}", reservation.getQuantity(), reservation.getPid(), oid);
        }
    }
}
