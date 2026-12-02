
package com.surf.surfspot.service;

import com.surf.surfspot.repository.SpotRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;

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

    // 사용자 입력 조건에 따른 서핑스팟 복합 검색
    public List<Map<String, Object>> searchSpots(
            String keyword,
            String regionType,
            String seabed,
            Double minDepth,
            Double maxDepth,
            LocalDate date,
            Double minWave
    ) {
        return spotRepository.searchSpots(
                keyword,
                regionType,
                seabed,
                minDepth,
                maxDepth,
                date,
                minWave
        );
    }

    public Map<String, Object> findSpotByName(String name) {
        return spotRepository.findSpotByName(name);
    }

    public List<Map<String, Object>> findWaveObservations(
            String spotName,
            LocalDate from,
            LocalDate to,
            Double minWave
    ) {
        return spotRepository.findWaveObservations(spotName, from, to, minWave);
    }

    // 지역 특성 선택 목록 조회
    public List<String> getRegionTypes() {
        return spotRepository.findRegionTypes();
    }

    // 해저 지형 선택 목록 조회
    public List<String> getSeabeds() {
        return spotRepository.findSeabeds();
    }
}
