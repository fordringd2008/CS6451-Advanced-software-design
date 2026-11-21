package com.hotel.loyalty.points.service.impl;

import com.hotel.loyalty.points.domain.PointsRuleDO;
import com.hotel.loyalty.points.dto.PointsRuleDTO;
import com.hotel.loyalty.points.mapper.PointsRuleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Unit tests for {@link PointsRuleServiceImpl}: rule-type and period validation. */
class PointsRuleServiceImplTest {

    private PointsRuleMapper mapper;
    private PointsRuleServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(PointsRuleMapper.class);
        service = new PointsRuleServiceImpl(mapper);
    }

    private PointsRuleDTO dto(int type) {
        PointsRuleDTO d = new PointsRuleDTO();
        d.setName("rule");
        d.setType(type);
        d.setThreshold(500);
        d.setPointsRatio(150);
        return d;
    }

    @Test
    void testCreateRule_whenByLevel_shouldIgnoreThreshold() {
        String prid = service.createRule(dto(1));

        ArgumentCaptor<PointsRuleDO> captor = ArgumentCaptor.forClass(PointsRuleDO.class);
        verify(mapper).insert(captor.capture());
        assertThat(prid).startsWith("PR-").hasSize(11);
        assertThat(captor.getValue().getThreshold()).isNull();
    }

    @Test
    void testCreateRule_whenInvalidType_shouldThrow() {
        assertThatThrownBy(() -> service.createRule(dto(9)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid rule type");
        verify(mapper, never()).insert(any());
    }

    @Test
    void testCreateRule_whenPeriodStartNotBeforeEnd_shouldThrow() {
        PointsRuleDTO d = dto(2);
        d.setStartTime(LocalDateTime.of(2026, 12, 31, 0, 0));
        d.setEndTime(LocalDateTime.of(2026, 1, 1, 0, 0));

        assertThatThrownBy(() -> service.createRule(d))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("start time must be before end time");
    }

    @Test
    void testUpdateRule_whenNotFound_shouldThrow() {
        assertThatThrownBy(() -> service.updateRule("PR-404", dto(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rule not found");
    }
}
