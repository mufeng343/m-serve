package com.zjgsu.gjh.menu_service.controller;

import com.zjgsu.gjh.menu_service.common.ApiResponse;
import com.zjgsu.gjh.menu_service.model.Cuisine;
import com.zjgsu.gjh.menu_service.service.CuisineService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cuisines")
public class CuisineController {

    @Autowired
    private CuisineService cuisineService;

    // 获取所有菜品
    @GetMapping
    public ResponseEntity<ApiResponse<List<Cuisine>>> getAllCuisines() {
        List<Cuisine> cuisines = cuisineService.getAllCuisines();
        return ResponseEntity.ok(ApiResponse.success(cuisines));
    }

    // 搜索菜品
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<Cuisine>>> searchCuisines(
            @RequestParam(required = false) String keyword) {

        if (keyword != null && !keyword.trim().isEmpty()) {
            List<Cuisine> cuisines = cuisineService.searchCuisinesByTitle(keyword);
            return ResponseEntity.ok(ApiResponse.success(cuisines));
        }

        return ResponseEntity.status(400)
                .body(ApiResponse.error(400, "必须提供keyword参数"));
    }

    // 根据菜品代码查询
    @GetMapping("/code/{code}")
    public ResponseEntity<ApiResponse<Cuisine>> getCuisineByCode(@PathVariable String code) {
        return cuisineService.getCuisineByCode(code)
                .map(cuisine -> ResponseEntity.ok(ApiResponse.success(cuisine)))
                .orElse(ResponseEntity.status(404)
                        .body(ApiResponse.error(404, "菜品不存在: " + code)));
    }

    // 获取可用菜品
    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<Cuisine>>> getAvailableCuisines() {
        List<Cuisine> cuisines = cuisineService.getAvailableCuisines();
        return ResponseEntity.ok(ApiResponse.success(cuisines));
    }

    // 根据ID获取菜品
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Cuisine>> getCuisineById(@PathVariable String id) {
        return cuisineService.getCuisineById(id)
                .map(cuisine -> ResponseEntity.ok(ApiResponse.success(cuisine)))
                .orElse(ResponseEntity.status(404)
                        .body(ApiResponse.error(404, "菜品不存在")));
    }

    // 创建菜品
    @PostMapping
    public ResponseEntity<ApiResponse<Cuisine>> createCuisine(@Valid @RequestBody Cuisine cuisine) {
        try {
            Cuisine createdCuisine = cuisineService.createCuisine(cuisine);
            return ResponseEntity.status(201)
                    .body(ApiResponse.created("菜品创建成功", createdCuisine));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400)
                    .body(ApiResponse.error(400, e.getMessage()));
        }
    }

    // 更新菜品
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Cuisine>> updateCuisine(
            @PathVariable String id,
            @Valid @RequestBody Cuisine cuisine) {
        try {
            Cuisine updatedCuisine = cuisineService.updateCuisine(id, cuisine);
            return ResponseEntity.ok(ApiResponse.success("菜品更新成功", updatedCuisine));
        } catch (IllegalArgumentException e) {
            if (e.getMessage().contains("不存在")) {
                return ResponseEntity.status(404)
                        .body(ApiResponse.error(404, e.getMessage()));
            }
            return ResponseEntity.status(400)
                    .body(ApiResponse.error(400, e.getMessage()));
        }
    }

    // 部分更新菜品
    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<Cuisine>> partialUpdateCuisine(
            @PathVariable String id,
            @RequestBody Map<String, Object> updates) {
        try {
            Cuisine cuisine = cuisineService.getCuisineById(id)
                    .orElseThrow(() -> new IllegalArgumentException("菜品不存在: " + id));

            // 只更新提供的字段
            if (updates.containsKey("enrolled")) {
                cuisine.setEnrolled((Integer) updates.get("enrolled"));
            }
            if (updates.containsKey("title")) {
                cuisine.setTitle((String) updates.get("title"));
            }
            if (updates.containsKey("capacity")) {
                cuisine.setCapacity((Integer) updates.get("capacity"));
            }

            Cuisine updatedCuisine = cuisineService.updateCuisine(id, cuisine);
            return ResponseEntity.ok(ApiResponse.success("菜品更新成功", updatedCuisine));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.error(404, e.getMessage()));
        }
    }

    // 删除菜品
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCuisine(@PathVariable String id) {
        try {
            cuisineService.deleteCuisine(id);
            return ResponseEntity.ok(ApiResponse.noContent("菜品删除成功"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.error(404, e.getMessage()));
        }
    }
}
