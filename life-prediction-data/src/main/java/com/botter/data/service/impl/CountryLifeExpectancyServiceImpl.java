package com.botter.data.service.impl;

import com.botter.data.entity.CountryLifeExpectancyEntity;
import com.botter.data.mapper.CountryLifeExpectancyMapper;
import com.botter.data.service.ICountryLifeExpectancyService;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 国家寿命数据服务实现
 *
 * @author Botter
 */
@Service
public class CountryLifeExpectancyServiceImpl extends ServiceImpl<CountryLifeExpectancyMapper, CountryLifeExpectancyEntity>
        implements ICountryLifeExpectancyService {

    @Override
    public Page<CountryLifeExpectancyEntity> pageQuery(Integer pageNum, Integer pageSize, String countryCode, String region, Integer year) {
        QueryWrapper query = QueryWrapper.create()
                .where("deleted = 0");

        if (countryCode != null && !countryCode.isEmpty()) {
            query.and("country_code = ?", countryCode);
        }
        if (region != null && !region.isEmpty()) {
            query.and("region = ?", region);
        }
        if (year != null) {
            query.and("year = ?", year);
        }

        query.orderBy("year", false).orderBy("life_expectancy_total", false);

        return page(Page.of(pageNum, pageSize), query);
    }

    @Override
    public List<CountryLifeExpectancyEntity> getHistoryByCountry(String countryCode) {
        QueryWrapper query = QueryWrapper.create()
                .where("country_code = ?", countryCode)
                .and("deleted = 0")
                .orderBy("year", true);
        return list(query);
    }

    @Override
    public List<String> getAllRegions() {
        QueryWrapper query = QueryWrapper.create()
                .select("DISTINCT region")
                .where("deleted = 0");
        return listAs(query, String.class);
    }

    @Override
    public List<Integer> getAllYears() {
        QueryWrapper query = QueryWrapper.create()
                .select("DISTINCT year")
                .where("deleted = 0")
                .orderBy("year", false);
        return listAs(query, Integer.class);
    }

    @Override
    public List<CountryLifeExpectancyEntity> compareCountries(List<String> countryCodes, Integer year) {
        QueryWrapper query = QueryWrapper.create()
                .where("deleted = 0")
                .and("year = ?", year);
        // IN 查询需要特殊处理
        StringBuilder inClause = new StringBuilder("country_code IN (");
        for (int i = 0; i < countryCodes.size(); i++) {
            inClause.append("?");
            if (i < countryCodes.size() - 1) {
                inClause.append(",");
            }
        }
        inClause.append(")");
        query.and(inClause.toString(), countryCodes.toArray());
        query.orderBy("life_expectancy_total", false);
        return list(query);
    }

    @Override
    public List<CountryLifeExpectancyEntity> getRegionStats(Integer year) {
        QueryWrapper query = QueryWrapper.create()
                .where("year = ?", year)
                .and("deleted = 0")
                .orderBy("region", true).orderBy("life_expectancy_total", false);
        return list(query);
    }
}
