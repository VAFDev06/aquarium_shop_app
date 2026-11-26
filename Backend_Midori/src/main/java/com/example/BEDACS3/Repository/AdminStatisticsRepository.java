package com.example.BEDACS3.Repository;

import java.util.List;
import java.util.Map;

public interface AdminStatisticsRepository {
    Map<String, Object> getOverview(String fromDate, String toDate);
    List<Map<String, Object>> getHourlyRevenue(String date);
    List<Map<String, Object>> getDailyRevenue(String fromDate, String toDate);
    List<Map<String, Object>> getWeeklyRevenue(int weeksLimit);
    List<Map<String, Object>> getMonthlyRevenue(int monthsLimit);
    List<Map<String, Object>> getYearlyRevenue(int yearsLimit);
    List<Map<String, Object>> getTopProducts(String fromDate, String toDate, int limit);
    List<Map<String, Object>> getHotelStatistics(String fromDate, String toDate);
    List<Map<String, Object>> getOrderStatusDistribution(String fromDate, String toDate);
}
