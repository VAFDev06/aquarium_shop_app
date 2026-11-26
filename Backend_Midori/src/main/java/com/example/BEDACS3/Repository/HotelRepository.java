package com.example.BEDACS3.Repository;

import com.example.BEDACS3.Repository.entity.HotelEntity;
import java.util.List;

public interface HotelRepository {
    List<HotelEntity> findAll();
    HotelEntity findById(int id);
    int insert(HotelEntity hotel);
    boolean update(HotelEntity hotel);
    boolean delete(int id);
    List<java.util.Map<String, Object>> getRevenueByHotel();
    List<java.util.Map<String, Object>> getStaffByHotel(int hotelId);
}
