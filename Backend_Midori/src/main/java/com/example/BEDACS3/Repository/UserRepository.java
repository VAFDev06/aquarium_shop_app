package com.example.BEDACS3.Repository;

import com.example.BEDACS3.Repository.entity.UserEntity;
import com.example.BEDACS3.Service.model.address.AddressDTO;
import com.example.BEDACS3.Service.model.address.HotelDTO;

import java.util.List;
import java.util.Map;

public interface UserRepository {
    UserEntity findByEmail(String email);
    boolean existsByEmail(String email);
    UserEntity save(UserEntity user);
    UserEntity getNameReviewById(Integer userId);
    boolean updateUserInfo(String email, String name, String phone, String avatar);

    // API Địa chỉ & Khách sạn mới
    List<AddressDTO> getMyAddresses(int userId);
    boolean insertAddress(int userId, int hotelId, String roomNumber, String guestName);
    boolean updateAddress(int id, int userId, int hotelId, String roomNumber, String guestName);
    boolean deleteAddress(int id, int userId);
    List<HotelDTO> getAllHotels();

    Map<String, Integer> getOrderCounts(int userId);
    boolean updateCartQuantity(int cartId, int userId, int quantity);
    boolean updatePassword(String email, String newPasswordHashed);
    UserEntity findById(int id);
    String getRoleName(int roleid);
}