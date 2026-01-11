#!/bin/bash

echo "=== TC001: 用户注册测试 ==="
# 用户注册测试（需要学号格式为S+7位数字，如S2023001）
curl -X POST http://localhost:8181/api/students \
-H "Content-Type: application/json" \
-d '{"studentId":"S2023001","name":"测试学生","password":"test123","email":"test@example.com","major":"计算机科学","grade":"2023"}'
echo -e "\n"

echo "=== TC002: 用户登录测试 ==="
# 用户登录测试
curl -X POST http://localhost:8080/api/auth/login \
-H "Content-Type: application/json" \
-d '{"studentId":"S2023001","password":"test123"}'
echo -e "\n"

echo "=== TC003: 菜品创建测试 ==="
# 菜品创建测试（注意：需要先获取token，这里假设已经登录成功）
# 如果需要token，可以先执行登录获取token，然后替换<token>
# 这里简化处理，先测试不带token的情况
curl -X POST http://localhost:8082/api/cuisines \
-H "Content-Type: application/json" \
-d '{"code":"TEST001","title":"测试菜品","name":"测试菜品","description":"功能测试菜品","price":20.00,"capacity":50}'
echo -e "\n"

echo "=== TC004: 获取菜品列表测试 ==="
# 先获取菜品列表，获取菜品code
curl -X GET http://localhost:8082/api/cuisines
echo -e "\n"

echo "=== TC005: 选菜品测试 ==="
# 选菜品测试（需要有效的cuisineCode）
# 注意：这里需要替换为实际的cuisineCode，假设为TEST001
curl -X POST http://localhost:8183/api/orders \
-H "Content-Type: application/json" \
-d '{"studentId":"S2023001","cuisineCode":"TEST001"}'
echo -e "\n"

echo "=== TC007: 负载均衡测试 ==="
# 负载均衡测试
for i in {1..5}; do
  echo "请求 $i:"
  curl -s http://localhost:8083/api/orders/userport
  echo -e "\n"
done