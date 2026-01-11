package com.zjgsu.gjh.order_service.client;

import com.zjgsu.gjh.order_service.common.ApiResponse;
import com.zjgsu.gjh.order_service.model.CuisineDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(
    name = "menu-service",
    fallback = MenuClientFallback.class
)
public interface MenuClient {
    
    @GetMapping("/api/cuisines/code/{code}")
    ApiResponse<CuisineDto> getCuisineByCode(@PathVariable("code") String code);
    
    @GetMapping("/api/cuisines/{id}")
    ApiResponse<CuisineDto> getCuisineById(@PathVariable("id") String id);
    
    @PatchMapping("/api/cuisines/{id}")
    ApiResponse<CuisineDto> partialUpdateCuisine(
        @PathVariable("id") String id,
        @RequestBody Map<String, Object> updates);
}
