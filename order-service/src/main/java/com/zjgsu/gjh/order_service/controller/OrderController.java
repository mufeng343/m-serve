package com.zjgsu.gjh.order_service.controller;

import com.zjgsu.gjh.order_service.common.ApiResponse;
import com.zjgsu.gjh.order_service.model.Order;
import com.zjgsu.gjh.order_service.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import org.slf4j.Logger;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    //private final UserClient userClient;

    @Autowired
    private RestTemplate restTemplate;

    private static final Logger log = org.slf4j.LoggerFactory.getLogger(OrderController.class);

    // @Value("${user-service.url:http://user-service:8081}")
    // private String userServiceUrl;

    private static final String USER_SERVICE_NAME = "customer-service";
    private static final String CATALOG_SERVICE_NAME = "menu-service";

//    @Value("${server.port:8083}")
//    private String serverPort;

    String containerName = System.getenv("CONTAINER_NAME");
    String externalPort = System.getenv("EXTERNAL_PORT");

    @GetMapping("/port")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPort() {
        Map<String, Object> ContainerData = new HashMap<>();
        ContainerData.put("containerName", containerName);
        ContainerData.put("Port", externalPort);
        return ResponseEntity.ok(ApiResponse.success(ContainerData));
    }

    @GetMapping("/userport")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUserPort() {
        try {
            String url = "http://" + USER_SERVICE_NAME + "/api/students/port";
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

            Map<String, Object> responseData = new HashMap<>();
//            responseData.put("enrollmentService", Map.of(
//                "containerName", containerName,
//                "port", externalPort
//            ));
            responseData.put("userService", response.getBody());

            return ResponseEntity.ok(ApiResponse.success(responseData));
        } catch (Exception e) {
            Map<String, Object> errorData = new HashMap<>();
            errorData.put("orderService", Map.of(
                "containerName", containerName,
                "port", externalPort
            ));
            errorData.put("userService", Map.of(
                "error", "无法连接到customer-service: " + e.getMessage()
            ));
            return ResponseEntity.ok(ApiResponse.success(errorData));
        }
    }

    @GetMapping("/cuisineport")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCuisinePort() {
        try {
            String url = "http://" + CATALOG_SERVICE_NAME + "/api/cuisines/port";
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

            Map<String, Object> responseData = new HashMap<>();
//            responseData.put("enrollmentService", Map.of(
//                "containerName", containerName,
//                "port", externalPort
//            ));
            responseData.put("menuService", response.getBody());

            return ResponseEntity.ok(ApiResponse.success(responseData));
        } catch (Exception e) {
            Map<String, Object> errorData = new HashMap<>();
            errorData.put("orderService", Map.of(
                "containerName", containerName,
                "port", externalPort
            ));
            errorData.put("menuService", Map.of(
                "error", "无法连接到menu-service: " + e.getMessage()
            ));
            return ResponseEntity.ok(ApiResponse.success(errorData));
        }
    }


    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAllOrders() {
        List<Order> orders = orderService.getAllOrders();
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("orders", orders);
        //responseData.put("port", hostPort);
        //responseData.put("containerPort", serverPort);
        return ResponseEntity.ok(ApiResponse.success(responseData));
    }

    @GetMapping("/cuisine/{cuisineId}")
    public ResponseEntity<ApiResponse<List<Order>>> getOrdersByCuisineId(
            @PathVariable String cuisineId) {
        List<Order> orders = orderService.getOrdersByCuisineId(cuisineId);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<ApiResponse<List<Order>>> getOrdersByStudentId(
            @PathVariable String studentId) {
        List<Order> orders = orderService.getOrdersByStudentId(studentId);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Order>> createOrder(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Username", required = false) String username,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestBody Map<String, String> request) {
        try {
            String cuisineCode = request.get("cuisineCode");
            String studentId = request.get("studentId");

            if (cuisineCode == null || studentId == null) {
                return ResponseEntity.status(401)//888
                        .body(ApiResponse.error(406, "cuisineCode和studentId不能为空")); //888
            }

            // 记录网关传递的用户信息（用于调试和审计）
            if (userId != null || username != null || userRole != null) {
                log.info("下单请求 - 用户信息: userId={}, username={}, role={}, cuisineCode={}, studentId={}",
                        userId, username, userRole, cuisineCode, studentId);
            }

            Order order = orderService.createOrder(cuisineCode, studentId);
            return ResponseEntity.status(201)
                    .body(ApiResponse.success("下单成功", order));
        } catch (IllegalArgumentException e) {
            // 检查是否是服务不可用错误
            String message = e.getMessage();
            if (message != null &&
                (message.startsWith("用户服务暂时不可用") ||
                 message.startsWith("菜品服务暂时不可用") ||
                 message.contains("服务暂时不可用") ||
                 message.contains("用户服务暂时不可用") ||
                 message.contains("菜品服务暂时不可用"))) {
                // 服务不可用错误，重新抛出，让GlobalExceptionHandler处理
                throw e;
            }

            // 其他业务错误
            int statusCode = e.getMessage().contains("不存在") ? 404 : 405;//888
            return ResponseEntity.status(statusCode)
                    .body(ApiResponse.error(statusCode, e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.status(503)
                    .body(ApiResponse.error(503, "服务暂时不可用: " + e.getMessage()));
        }
    }

    @GetMapping("/count/{cuisineId}")
    public ResponseEntity<ApiResponse<Integer>> getCuisineOrderCount(
            @PathVariable String cuisineId) {
        int count = orderService.getCuisineOrderCount(cuisineId);
        return ResponseEntity.ok(ApiResponse.success(count));
    }

    @GetMapping("/isOrdered")
    public ResponseEntity<ApiResponse<Boolean>> isStudentOrdered(
            @RequestParam String cuisineId,
            @RequestParam String studentId) {
        boolean ordered = orderService.isStudentOrdered(cuisineId, studentId);
        return ResponseEntity.ok(ApiResponse.success(ordered));
    }
}
