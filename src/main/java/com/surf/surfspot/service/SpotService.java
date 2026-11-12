
package com.surf.surfspot.service;

import com.surf.surfspot.repository.SpotRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class SpotService {

    private final SpotRepository spotRepository;

    public SpotService(SpotRepository spotRepository) {
        this.spotRepository = spotRepository;
    }

    // 서핑스팟 전체 목록 조회
    public List<Map<String, Object>> getAllSpots() {
        return spotRepository.findAll();
    }

    // 서핑스팟 총 개수 조회
    public int getSpotCount() {
        return spotRepository.count();
    }
}
