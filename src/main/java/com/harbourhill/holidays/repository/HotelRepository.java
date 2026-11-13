package com.harbourhill.holidays.repository;

import com.harbourhill.holidays.model.Hotel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HotelRepository extends JpaRepository<Hotel, Long> {

    List<Hotel> findByActiveTrueOrderByName();

    List<Hotel> findByCityIgnoreCaseAndActiveTrue(String city);
}
