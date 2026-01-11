package com.zjgsu.gjh.order_service.client;

import com.zjgsu.gjh.order_service.common.ApiResponse;
import com.zjgsu.gjh.order_service.model.CuisineDto;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class MenuClientFallback implements MenuClient {
    
    @Override
    public ApiResponse<CuisineDto> getCuisineByCode(String code) {
        // 返回一个表示服务不可用的响应
        return ApiResponse.error(503, "菜品服务暂时不可用，无法获取菜品信息（菜品代码: " + code + "）");
    }
    
    @Override
    public ApiResponse<CuisineDto> getCuisineById(String id) {
        // 返回一个表示服务不可用的响应
        return ApiResponse.error(503, "菜品服务暂时不可用，无法获取菜品信息（ID: " + id + "）");
    }
    
    @Override
    public ApiResponse<CuisineDto> partialUpdateCuisine(String id, Map<String, Object> updates) {
        // 返回一个表示服务不可用的响应
        return ApiResponse.error(503, "菜品服务暂时不可用，无法更新菜品信息（ID: " + id + "）");
    }
}
