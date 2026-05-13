package com.botter.data.service.impl;

import com.botter.data.entity.LifeExpectancyDataEntity;
import com.botter.data.mapper.LifeExpectancyDataMapper;
import com.botter.data.service.ILifeExpectancyDataService;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * WHO生命预期数据服务实现
 *
 * @author Botter
 */
@Service
public class LifeExpectancyDataServiceImpl extends ServiceImpl<LifeExpectancyDataMapper, LifeExpectancyDataEntity>
        implements ILifeExpectancyDataService {

    @Override
    public Page<LifeExpectancyDataEntity> pageQuery(Integer pageNum, Integer pageSize, String country, String region, Integer year) {
        QueryWrapper query = QueryWrapper.create();

        if (country != null && !country.isEmpty()) {
            query.and("country_req LIKE CONCAT('%', ?, '%')", country);
        }
        if (region != null && !region.isEmpty()) {
            query.and("region_req = ?", region);
        }
        if (year != null) {
            query.and("Year = ?", year);
        }

        query.orderBy("Year", false).orderBy("Life_expectancy", false);
        return page(Page.of(pageNum, pageSize), query);
    }

    @Override
    public List<LifeExpectancyDataEntity> listByYear(Integer year) {
        QueryWrapper query = QueryWrapper.create()
                .where("Year = ?", year)
                .orderBy("region_req", true)
                .orderBy("Life_expectancy", false);
        return list(query);
    }

    @Override
    public List<LifeExpectancyDataEntity> getHistoryByCountry(String country) {
        QueryWrapper query = QueryWrapper.create()
                .where("country_req = ?", country)
                .orderBy("Year", true);
        return list(query);
    }

    @Override
    public List<String> getAllRegions() {
        QueryWrapper query = QueryWrapper.create()
                .select("DISTINCT region_req")
                .where("region_req IS NOT NULL AND region_req != ''");
        return listAs(query, String.class);
    }

    @Override
    public List<Integer> getAllYears() {
        QueryWrapper query = QueryWrapper.create()
                .select("DISTINCT Year")
                .orderBy("Year", false);
        return listAs(query, Integer.class);
    }

    @Override
    public List<LifeExpectancyDataEntity> compareCountries(List<String> countries, Integer year) {
        QueryWrapper query = QueryWrapper.create()
                .where("Year = ?", year);
        StringBuilder inClause = new StringBuilder("country_req IN (");
        for (int i = 0; i < countries.size(); i++) {
            inClause.append("?");
            if (i < countries.size() - 1) inClause.append(",");
        }
        inClause.append(")");
        query.and(inClause.toString(), countries.toArray());
        query.orderBy("Life_expectancy", false);
        return list(query);
    }
}
