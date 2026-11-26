package com.example.BEDACS3.Service.impl;

import com.example.BEDACS3.Repository.AdminStatisticsRepository;
import com.example.BEDACS3.Service.AdminStatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class AdminStatisticsServiceImpl implements AdminStatisticsService {

    @Autowired
    private AdminStatisticsRepository statisticsRepository;

    @Override
    public Map<String, Object> getOverview(String fromDate, String toDate) {
        return statisticsRepository.getOverview(fromDate, toDate);
    }

    @Override
    public List<Map<String, Object>> getHourlyRevenue(String date) {
        return statisticsRepository.getHourlyRevenue(date);
    }

    @Override
    public List<Map<String, Object>> getDailyRevenue(String fromDate, String toDate) {
        return statisticsRepository.getDailyRevenue(fromDate, toDate);
    }

    @Override
    public List<Map<String, Object>> getWeeklyRevenue(int weeksLimit) {
        return statisticsRepository.getWeeklyRevenue(weeksLimit);
    }

    @Override
    public List<Map<String, Object>> getMonthlyRevenue(int monthsLimit) {
        return statisticsRepository.getMonthlyRevenue(monthsLimit);
    }

    @Override
    public List<Map<String, Object>> getYearlyRevenue(int yearsLimit) {
        return statisticsRepository.getYearlyRevenue(yearsLimit);
    }

    @Override
    public List<Map<String, Object>> getTopProducts(String fromDate, String toDate, int limit) {
        return statisticsRepository.getTopProducts(fromDate, toDate, limit);
    }

    @Override
    public List<Map<String, Object>> getHotelStatistics(String fromDate, String toDate) {
        return statisticsRepository.getHotelStatistics(fromDate, toDate);
    }

    @Override
    public List<Map<String, Object>> getOrderStatusDistribution(String fromDate, String toDate) {
        return statisticsRepository.getOrderStatusDistribution(fromDate, toDate);
    }
}
