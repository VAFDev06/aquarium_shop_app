package com.example.BEDACS3.controller;

import com.example.BEDACS3.Service.AdminStatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

@RestController
@RequestMapping("/api/admin/statistics")
@CrossOrigin("*")
public class AdminStatisticsController {

    @Autowired
    private AdminStatisticsService statisticsService;

    private String[] resolveDateRange(String timeRange, String from, String to) {
        if (from != null && !from.isBlank()) {
            return new String[]{from, to};
        }
        if (timeRange == null || timeRange.isBlank()) {
            return new String[]{null, null};
        }

        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        switch (timeRange.toLowerCase().trim()) {
            case "today":
                return new String[]{today.format(fmt), today.format(fmt)};
            case "yesterday":
                LocalDate yest = today.minusDays(1);
                return new String[]{yest.format(fmt), yest.format(fmt)};
            case "7days":
                return new String[]{today.minusDays(7).format(fmt), today.format(fmt)};
            case "this_week":
                LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                return new String[]{weekStart.format(fmt), today.format(fmt)};
            case "last_week":
                LocalDate lastWeekMon = today.minusWeeks(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                LocalDate lastWeekSun = lastWeekMon.plusDays(6);
                return new String[]{lastWeekMon.format(fmt), lastWeekSun.format(fmt)};
            case "this_month":
                LocalDate monthStart = today.withDayOfMonth(1);
                return new String[]{monthStart.format(fmt), today.format(fmt)};
            case "last_month":
                LocalDate lastMonthStart = today.minusMonths(1).withDayOfMonth(1);
                LocalDate lastMonthEnd = lastMonthStart.with(TemporalAdjusters.lastDayOfMonth());
                return new String[]{lastMonthStart.format(fmt), lastMonthEnd.format(fmt)};
            case "this_year":
                LocalDate yearStart = today.withDayOfYear(1);
                return new String[]{yearStart.format(fmt), today.format(fmt)};
            default:
                return new String[]{null, null};
        }
    }

    @GetMapping("/overview")
    public ResponseEntity<?> getOverview(
            @RequestParam(value = "timeRange", required = false) String timeRange,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to) {
        String[] range = resolveDateRange(timeRange, from, to);
        return ResponseEntity.ok(statisticsService.getOverview(range[0], range[1]));
    }

    @GetMapping("/revenue")
    public ResponseEntity<?> getRevenue(
            @RequestParam(value = "period", defaultValue = "daily") String period,
            @RequestParam(value = "date", required = false) String date,
            @RequestParam(value = "timeRange", required = false) String timeRange,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to,
            @RequestParam(value = "limit", defaultValue = "12") int limit) {
        switch (period.toLowerCase().trim()) {
            case "hourly":
                return ResponseEntity.ok(statisticsService.getHourlyRevenue(date));
            case "daily":
                String[] range = resolveDateRange(timeRange, from, to);
                return ResponseEntity.ok(statisticsService.getDailyRevenue(range[0], range[1]));
            case "weekly":
                return ResponseEntity.ok(statisticsService.getWeeklyRevenue(limit));
            case "monthly":
                return ResponseEntity.ok(statisticsService.getMonthlyRevenue(limit));
            case "yearly":
                return ResponseEntity.ok(statisticsService.getYearlyRevenue(limit));
            default:
                return ResponseEntity.ok(statisticsService.getDailyRevenue(from, to));
        }
    }

    @GetMapping("/revenue/hourly")
    public ResponseEntity<?> getHourlyRevenue(
            @RequestParam(value = "date", required = false) String date) {
        return ResponseEntity.ok(statisticsService.getHourlyRevenue(date));
    }

    @GetMapping("/revenue/daily")
    public ResponseEntity<?> getDailyRevenue(
            @RequestParam(value = "timeRange", required = false) String timeRange,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to) {
        String[] range = resolveDateRange(timeRange, from, to);
        return ResponseEntity.ok(statisticsService.getDailyRevenue(range[0], range[1]));
    }

    @GetMapping("/revenue/weekly")
    public ResponseEntity<?> getWeeklyRevenue(
            @RequestParam(value = "limit", defaultValue = "8") int limit) {
        return ResponseEntity.ok(statisticsService.getWeeklyRevenue(limit));
    }

    @GetMapping("/revenue/monthly")
    public ResponseEntity<?> getMonthlyRevenue(
            @RequestParam(value = "limit", defaultValue = "12") int limit) {
        return ResponseEntity.ok(statisticsService.getMonthlyRevenue(limit));
    }

    @GetMapping("/revenue/yearly")
    public ResponseEntity<?> getYearlyRevenue(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        return ResponseEntity.ok(statisticsService.getYearlyRevenue(limit));
    }

    @GetMapping("/top-products")
    public ResponseEntity<?> getTopProducts(
            @RequestParam(value = "timeRange", required = false) String timeRange,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        String[] range = resolveDateRange(timeRange, from, to);
        return ResponseEntity.ok(statisticsService.getTopProducts(range[0], range[1], limit));
    }

    @GetMapping("/hotels")
    public ResponseEntity<?> getHotelStatistics(
            @RequestParam(value = "timeRange", required = false) String timeRange,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to) {
        String[] range = resolveDateRange(timeRange, from, to);
        return ResponseEntity.ok(statisticsService.getHotelStatistics(range[0], range[1]));
    }

    @GetMapping("/orders")
    public ResponseEntity<?> getOrderStatusDistribution(
            @RequestParam(value = "timeRange", required = false) String timeRange,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to) {
        String[] range = resolveDateRange(timeRange, from, to);
        return ResponseEntity.ok(statisticsService.getOrderStatusDistribution(range[0], range[1]));
    }
}
