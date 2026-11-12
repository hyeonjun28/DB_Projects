
package com.surf.surfspot.service;

import com.surf.surfspot.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;

    public ReservationService(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    // 예약 전체 목록 조회
    public List<Map<String, Object>> getAllReservations() {
        return reservationRepository.findAll();
    }

    // 예약 전체 건수 조회
    public int getReservationCount() {
        return reservationRepository.count();
    }
}
