package com.zjgsu.gjh.order_service.service;

import com.zjgsu.gjh.order_service.client.UserClient;
import com.zjgsu.gjh.order_service.client.MenuClient;
import com.zjgsu.gjh.order_service.common.ApiResponse;
import com.zjgsu.gjh.order_service.model.Order;
import com.zjgsu.gjh.order_service.model.StudentDto;
import com.zjgsu.gjh.order_service.model.CuisineDto;
import com.zjgsu.gjh.order_service.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@Transactional
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserClient userClient;

    @Autowired
    private MenuClient menuClient;

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public List<Order> getOrdersByCuisineId(String cuisineId) {
        return orderRepository.findByCuisineId(cuisineId);
    }

    public List<Order> getOrdersByStudentId(String studentId) {
        return orderRepository.findByStudentId(studentId);
    }

    @Transactional
    public Order createOrder(String cuisineCode, String studentId) {
        log.info("开始下单: cuisineCode={}, studentId={}", cuisineCode, studentId);

        // 1. 使用Feign Client调用用户服务验证学生存在
        log.info("调用用户服务获取学生信息: studentId={}", studentId);
        ApiResponse<StudentDto> studentResponse;
        try {
            studentResponse = userClient.getStudentByStudentId(studentId);
            log.info("用户服务调用成功，响应: code={}, message={}", 
                studentResponse != null ? studentResponse.getCode() : "null",
                studentResponse != null ? studentResponse.getMessage() : "null");
        } catch (Exception e) {
            log.error("调用用户服务异常: studentId={}, 异常类型: {}, 消息: {}", 
                studentId, e.getClass().getName(), e.getMessage());
            // 首先检查是否是连接错误（服务不可用）
            if (isConnectionError(e)) {
                log.error("用户服务连接失败（服务不可用）: studentId={}, error={}", studentId, e.getMessage());
                throw new IllegalArgumentException("用户服务暂时不可用，请稍后重试");
            }
            
            // 检查是否是404错误（学生不存在）
            String errorMessage = extractErrorMessageFromException(e, "学生");
            if (errorMessage != null && errorMessage.contains("不存在")) {
                log.error("学生不存在: {}, 错误: {}", studentId, errorMessage);
                throw new IllegalArgumentException("学生不存在: " + studentId);
            }
            
            // 其他所有异常都视为服务不可用
            log.error("调用用户服务失败: studentId={}, error={}", studentId, e.getMessage());
            throw new IllegalArgumentException("用户服务暂时不可用，请稍后重试");
        }
        
        // 检查Fallback返回的503响应
        if (studentResponse != null && studentResponse.getCode() == 503) {
            log.error("用户服务不可用（熔断器触发）: studentId={}, 响应: code={}, message={}", 
                studentId, studentResponse.getCode(), studentResponse.getMessage());
            throw new IllegalArgumentException(studentResponse.getMessage());
        }
        
        if (studentResponse == null || studentResponse.getCode() != 200) {
            log.error("学生不存在: {}, 响应: code={}, message={}", 
                studentId, 
                studentResponse != null ? studentResponse.getCode() : "null",
                studentResponse != null ? studentResponse.getMessage() : "null");
            
            // 检查是否是服务不可用错误
            if (studentResponse != null && studentResponse.getMessage() != null &&
                studentResponse.getMessage().contains("用户服务暂时不可用")) {
                throw new IllegalArgumentException(studentResponse.getMessage());
            }
            
            throw new IllegalArgumentException("学生不存在: " + studentId);
        }
        log.info("学生验证成功: {}", studentId);

        // 2. 使用Feign Client调用菜品目录服务验证菜品
        log.info("调用菜品服务获取菜品信息: cuisineCode={}", cuisineCode);
        ApiResponse<CuisineDto> cuisineResponse;
        try {
            cuisineResponse = menuClient.getCuisineByCode(cuisineCode);
        } catch (Exception e) {
            // 检查是否是连接错误（服务不可用）
            if (isConnectionError(e)) {
                log.error("菜品服务连接失败（服务不可用）: cuisineCode={}, error={}", cuisineCode, e.getMessage());
                throw new IllegalArgumentException("菜品目录服务暂时不可用，请稍后重试");
            }
            
            // 从异常信息中提取更具体的错误信息
            String errorMessage = extractErrorMessageFromException(e, "菜品");
            if (errorMessage != null && errorMessage.contains("不存在")) {
                log.error("菜品不存在: {}, 错误: {}", cuisineCode, errorMessage);
                throw new IllegalArgumentException("菜品不存在: " + cuisineCode);
            }
            log.error("调用菜品服务失败: cuisineCode={}, error={}", cuisineCode, e.getMessage());
            throw new IllegalArgumentException("菜品目录服务暂时不可用，请稍后重试");
        }
        
        if (cuisineResponse == null) {
            log.error("菜品服务返回空响应: cuisineCode={}", cuisineCode);
            throw new IllegalArgumentException("菜品目录服务暂时不可用，请稍后重试");
        }
        
        if (cuisineResponse.getCode() == 404) {
            log.error("菜品不存在: {}, 响应: {}", cuisineCode, cuisineResponse);
            throw new IllegalArgumentException("菜品不存在: " + cuisineCode);
        } else if (cuisineResponse.getCode() != 200) {
            log.error("菜品服务错误: cuisineCode={}, 响应: {}", cuisineCode, cuisineResponse);
//            throw new IllegalArgumentException("菜品目录服务错误: " + cuisineResponse.getMessage());
            throw new IllegalArgumentException(cuisineResponse.getMessage());
        }
        
        CuisineDto cuisineDto = cuisineResponse.getData();
        if (cuisineDto == null) {
            log.error("菜品数据为空: cuisineCode={}", cuisineCode);
            throw new IllegalArgumentException("菜品数据获取失败");
        }
        
        String cuisineId = cuisineDto.getId();
        Integer capacity = cuisineDto.getCapacity();
        Integer enrolled = cuisineDto.getEnrolled();

        log.info("菜品信息: cuisineId={}, capacity={}, enrolled={}", cuisineId, capacity, enrolled);

        // 3. 检查菜品容量
        if (enrolled >= capacity) {
            log.warn("菜品容量已满: cuisineId={}", cuisineId);
            throw new IllegalArgumentException("菜品容量已满");
        }

        // 4. 检查重复下单
        if (orderRepository.existsByCuisineIdAndStudentIdAndStatus(
                cuisineId, studentId, Order.OrderStatus.ACTIVE)) {
            log.warn("学生已下单该菜品: studentId={}, cuisineId={}", studentId, cuisineId);
            throw new IllegalArgumentException("学生已下单该菜品");
        }

        // 5. 创建订单记录
        Order order = new Order();
        order.setCuisineId(cuisineId);
        order.setStudentId(studentId);
        order.setStatus(Order.OrderStatus.ACTIVE);

        Order savedOrder = orderRepository.save(order);
        log.info("订单创建成功: orderId={}", savedOrder.getId());

        // 6. 更新菜品的已下单人数
        updateCuisineOrderedCount(cuisineId, enrolled + 1);

        return savedOrder;
    }

    @Transactional
    public void cancelOrder(String orderId) {
        log.info("开始取消订单: orderId={}", orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));

        if (order.getStatus() != Order.OrderStatus.ACTIVE) {
            log.warn("订单不是活跃状态: orderId={}, status={}", orderId, order.getStatus());
            throw new IllegalArgumentException("订单不是活跃状态");
        }

        String cuisineId = order.getCuisineId();
        order.setStatus(Order.OrderStatus.CANCELLED);
        orderRepository.save(order);
        log.info("订单状态更新为CANCELLED: orderId={}", orderId);

        // 获取当前订单人数并更新
        int currentCount = orderRepository.countActiveByCuisineId(cuisineId);
        updateCuisineOrderedCount(cuisineId, currentCount);
        log.info("取消订单完成: orderId={}, 当前菜品订单人数={}", orderId, currentCount);
    }

    private void updateCuisineOrderedCount(String cuisineId, int newCount) {
        Map<String, Object> updateData = Map.of("enrolled", newCount);
        try {
            // 使用Feign Client更新菜品订单人数
            ApiResponse<CuisineDto> response = menuClient.partialUpdateCuisine(cuisineId, updateData);
            if (response.getCode() == 200) {
                log.info("菜品订单人数更新成功: cuisineId={}, newCount={}", cuisineId, newCount);
            } else {
                log.error("菜品订单人数更新失败: cuisineId={}, response={}", cuisineId, response);
            }
        } catch (Exception e) {
            log.error("更新菜品订单人数失败: cuisineId={}, error={}", cuisineId, e.getMessage());
        }
    }

    public boolean hasStudentOrders(String studentId) {
        return orderRepository.hasActiveOrdersByStudentId(studentId);
    }

    public int getCuisineOrderCount(String cuisineId) {
        return orderRepository.countActiveByCuisineId(cuisineId);
    }

    public boolean isStudentOrdered(String cuisineId, String studentId) {
        return orderRepository.existsByCuisineIdAndStudentIdAndStatus(
                cuisineId, studentId, Order.OrderStatus.ACTIVE);
    }

    /**
     * 检查异常是否是连接错误（服务不可用）
     * @param e 异常
     * @return 如果是连接错误返回true，否则返回false
     */
    private boolean isConnectionError(Exception e) {
        if (e == null) {
            return false;
        }
        
        String errorMessage = e.getMessage();
        if (errorMessage == null) {
            return false;
        }
        
        // 检查常见的连接错误关键词
        String lowerErrorMessage = errorMessage.toLowerCase();
        return lowerErrorMessage.contains("connection") ||
               lowerErrorMessage.contains("connect") ||
               lowerErrorMessage.contains("timeout") ||
               lowerErrorMessage.contains("refused") ||
               lowerErrorMessage.contains("unavailable") ||
               lowerErrorMessage.contains("available") ||  // 添加available
               lowerErrorMessage.contains("no servers") || // 添加no servers
               lowerErrorMessage.contains("failed") ||
               lowerErrorMessage.contains("error") ||
               lowerErrorMessage.contains("ioexception") ||
               lowerErrorMessage.contains("socket") ||
               lowerErrorMessage.contains("network") ||
               lowerErrorMessage.contains("loadbalancer") || // 添加loadbalancer
               lowerErrorMessage.contains("load balancer"); // 添加load balancer
    }

    /**
     * 从异常中提取错误信息
     * @param e 异常
     * @param resourceType 资源类型（"学生"或"课程"）
     * @return 提取的错误信息，如果无法提取则返回null
     */
    private String extractErrorMessageFromException(Exception e, String resourceType) {
        if (e == null) {
            return null;
        }
        
        String errorMessage = e.getMessage();
        if (errorMessage == null) {
            return null;
        }
        
        // 检查是否包含404错误
        if (errorMessage.contains("404")) {
            // 尝试从错误信息中提取JSON响应
            // 错误信息格式示例: [404] during [GET] to [http://menu-service/api/cuisines/code/CSS301] [MenuClient#getCuisineByCode(String)]: [{"code":404,"message":"菜品不存在: CSS301","data":null}]
            int jsonStart = errorMessage.indexOf('{');
            int jsonEnd = errorMessage.lastIndexOf('}');
            if (jsonStart != -1 && jsonEnd != -1 && jsonEnd > jsonStart) {
                String jsonStr = errorMessage.substring(jsonStart, jsonEnd + 1);
                try {
                    // 简单提取"message"字段
                    int messageStart = jsonStr.indexOf("\"message\":\"");
                    if (messageStart != -1) {
                        messageStart += "\"message\":\"".length();
                        int messageEnd = jsonStr.indexOf("\"", messageStart);
                        if (messageEnd != -1) {
                            return jsonStr.substring(messageStart, messageEnd);
                        }
                    }
                } catch (Exception ex) {
                    log.warn("无法解析错误信息中的JSON: {}", jsonStr);
                }
            }
            
            // 如果无法解析JSON，返回默认错误信息
            return resourceType + "不存在";
        }
        
        return null;
    }
}
