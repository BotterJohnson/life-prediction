package com.botter.data.service.impl;

import com.botter.data.entity.HealthPlanEntity;
import com.botter.data.mapper.HealthPlanMapper;
import com.botter.data.service.IHealthPlanService;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.Date;
import java.util.List;

@Service
public class HealthPlanServiceImpl extends ServiceImpl<HealthPlanMapper, HealthPlanEntity> implements IHealthPlanService {
    private static final String DAILY_PREFIX = "\u3010\u65e5\u8ba1\u5212\u3011";
    private static final String WEEKLY_PREFIX = "\u3010\u5468\u8ba1\u5212\u3011";
    private static final String MONTHLY_PREFIX = "\u3010\u6708\u8ba1\u5212\u3011";
    private static final String YEARLY_PREFIX = "\u3010\u5e74\u8ba1\u5212\u3011";

    @Override
    public List<HealthPlanEntity> getPendingPlans(Long userId) {
        refreshRecurringPlans(userId);
        return list(QueryWrapper.create().where("user_id = ?", userId).and("status = 0").orderBy("create_time", false));
    }

    @Override
    public List<HealthPlanEntity> getAllPlans(Long userId) {
        refreshRecurringPlans(userId);
        return list(QueryWrapper.create().where("user_id = ?", userId).orderBy("status", true).orderBy("create_time", false));
    }

    @Override
    public void refreshRecurringPlans(Long userId) {
        List<HealthPlanEntity> plans = list(
                QueryWrapper.create()
                        .where("user_id = ?", userId)
                        .and("status = 1")
        );
        if (plans.isEmpty()) {
            return;
        }

        LocalDate today = LocalDate.now();
        Date now = new Date();
        for (HealthPlanEntity plan : plans) {
            if (!shouldReset(plan, today)) {
                continue;
            }
            plan.setStatus(0);
            plan.setUpdateTime(now);
            updateById(plan);
        }
    }

    @Override
    public boolean existsByUserIdAndTitle(Long userId, String title) {
        String normalizedTitle = normalizeTitle(title);
        if (normalizedTitle.isEmpty()) {
            return false;
        }
        return count(
                QueryWrapper.create()
                        .where("user_id = ?", userId)
                        .and("title = ?", normalizedTitle)
        ) > 0;
    }

    private boolean shouldReset(HealthPlanEntity plan, LocalDate today) {
        PlanCycle cycle = resolveCycle(plan.getTitle());
        if (cycle == PlanCycle.NONE) {
            return false;
        }

        Date baseTime = plan.getUpdateTime() != null ? plan.getUpdateTime() : plan.getCreateTime();
        if (baseTime == null) {
            return false;
        }

        LocalDate completedDate = baseTime.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        return switch (cycle) {
            case DAILY -> completedDate.isBefore(today);
            case WEEKLY -> startOfWeek(completedDate).isBefore(startOfWeek(today));
            case MONTHLY -> YearMonth.from(completedDate).isBefore(YearMonth.from(today));
            case YEARLY -> completedDate.getYear() < today.getYear();
            case NONE -> false;
        };
    }

    private LocalDate startOfWeek(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private PlanCycle resolveCycle(String title) {
        String normalizedTitle = normalizeTitle(title);
        if (normalizedTitle.startsWith(DAILY_PREFIX)) {
            return PlanCycle.DAILY;
        }
        if (normalizedTitle.startsWith(WEEKLY_PREFIX)) {
            return PlanCycle.WEEKLY;
        }
        if (normalizedTitle.startsWith(MONTHLY_PREFIX)) {
            return PlanCycle.MONTHLY;
        }
        if (normalizedTitle.startsWith(YEARLY_PREFIX)) {
            return PlanCycle.YEARLY;
        }
        return PlanCycle.NONE;
    }

    private String normalizeTitle(String title) {
        return title == null ? "" : title.trim();
    }

    private enum PlanCycle {
        DAILY,
        WEEKLY,
        MONTHLY,
        YEARLY,
        NONE
    }
}
