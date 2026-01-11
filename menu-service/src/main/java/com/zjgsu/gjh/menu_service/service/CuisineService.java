package com.zjgsu.gjh.menu_service.service;

import com.zjgsu.gjh.menu_service.model.Cuisine;
import com.zjgsu.gjh.menu_service.repository.CuisineRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CuisineService {

    @Autowired
    private CuisineRepository cuisineRepository;

    public List<Cuisine> getAllCuisines() {
        return cuisineRepository.findAll();
    }

    public Optional<Cuisine> getCuisineById(String id) {
        return cuisineRepository.findById(id);
    }

    public Optional<Cuisine> getCuisineByCode(String code) {
        return cuisineRepository.findByCode(code);
    }

    public Cuisine createCuisine(Cuisine cuisine) {
        if (cuisineRepository.findByCode(cuisine.getCode()).isPresent()) {
            throw new IllegalArgumentException("菜品代码已存在: " + cuisine.getCode());
        }
        return cuisineRepository.save(cuisine);
    }

    public Cuisine updateCuisine(String id, Cuisine cuisine) {
        if (!cuisineRepository.existsById(id)) {
            throw new IllegalArgumentException("菜品不存在: " + id);
        }

        Optional<Cuisine> existingCuisine = cuisineRepository.findByCode(cuisine.getCode());
        if (existingCuisine.isPresent() && !existingCuisine.get().getId().equals(id)) {
            throw new IllegalArgumentException("菜品代码已存在: " + cuisine.getCode());
        }

        cuisine.setId(id);
        return cuisineRepository.save(cuisine);
    }

    public void deleteCuisine(String id) {
        if (!cuisineRepository.existsById(id)) {
            throw new IllegalArgumentException("菜品不存在: " + id);
        }
        cuisineRepository.deleteById(id);
    }

    @Transactional
    public void updateEnrolledCount(String cuisineId, Integer enrolled) {
        Cuisine cuisine = cuisineRepository.findById(cuisineId)
                .orElseThrow(() -> new IllegalArgumentException("菜品不存在: " + cuisineId));
        cuisine.setEnrolled(enrolled);
        cuisineRepository.save(cuisine);
    }

    public List<Cuisine> getAvailableCuisines() {
        return cuisineRepository.findAvailableCuisines();
    }

    public List<Cuisine> searchCuisinesByTitle(String keyword) {
        return cuisineRepository.findByTitleContaining(keyword);
    }
}
