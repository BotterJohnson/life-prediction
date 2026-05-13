package com.botter.data.service;
import com.botter.data.entity.HealthPlanEntity;
import com.mybatisflex.core.service.IService;
import java.util.List;

public interface IHealthPlanService extends IService<HealthPlanEntity> {
    List<HealthPlanEntity> getPendingPlans(Long userId);
    List<HealthPlanEntity> getAllPlans(Long userId);
    void refreshRecurringPlans(Long userId);
    boolean existsByUserIdAndTitle(Long userId, String title);
}
