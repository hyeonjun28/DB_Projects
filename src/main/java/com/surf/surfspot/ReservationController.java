
package com.surf.surfspot;

import com.surf.surfspot.service.ReservationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    // 전체 예약 목록 조회
    @GetMapping("/api/reservations")
    public List<Map<String, Object>> getReservations() {
        return reservationService.getAllReservations();
    }

    // 전체 예약 건수 조회
    @GetMapping("/api/reservations/count")
    public int getReservationCount() {
        return reservationService.getReservationCount();
    }
}
