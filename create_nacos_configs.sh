#!/bin/bash

# Nacos配置中心配置创建脚本
# 使用此脚本批量创建微服务的Nacos配置

NACOS_URL="http://localhost:8848"
USERNAME="nacos"
PASSWORD="nacos"

# 检查Nacos服务是否可用
echo "检查Nacos服务是否可用..."
if ! curl -s "$NACOS_URL/nacos/" > /dev/null; then
    echo "错误: 无法连接到Nacos服务，请确保Nacos已启动"
    echo "尝试启动Nacos: docker-compose up -d nacos"
    exit 1
fi

echo "Nacos服务可用，开始创建配置..."

# 创建customer-service配置
echo "创建customer-service配置..."
curl -X POST "$NACOS_URL/nacos/v1/cs/configs" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "dataId=customer-service.yml&group=DEFAULT_GROUP&content=server:
  port: 8080
spring:
  datasource:
    url: jdbc:mysql://user-db:3306/user_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
    username: user_user
    password: user_pass
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
logging:
  level:
    com.zjgsu.gjh: DEBUG
    org.springframework.cloud.nacos: DEBUG"

if [ $? -eq 0 ]; then
    echo "✓ customer-service配置创建成功"
else
    echo "✗ customer-service配置创建失败"
fi

# 创建menu-service配置
echo "创建menu-service配置..."
curl -X POST "$NACOS_URL/nacos/v1/cs/configs" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "dataId=menu-service.yml&group=DEFAULT_GROUP&content=server:
  port: 8082
spring:
  datasource:
    url: jdbc:mysql://menu-db:3306/menu_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
    username: menu_user
    password: menu_pass
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
logging:
  level:
    com.zjgsu.gjh: DEBUG
    org.springframework.cloud.nacos: DEBUG"

if [ $? -eq 0 ]; then
    echo "✓ menu-service配置创建成功"
else
    echo "✗ menu-service配置创建失败"
fi

# 创建order-service配置
echo "创建order-service配置..."
curl -X POST "$NACOS_URL/nacos/v1/cs/configs" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "dataId=order-service.yml&group=DEFAULT_GROUP&content=server:
  port: 8080
spring:
  datasource:
    url: jdbc:mysql://order-db:3306/order_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
    username: order_user
    password: order_pass
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
logging:
  level:
    com.zjgsu.gjh: DEBUG
    org.springframework.cloud.nacos: DEBUG"

if [ $? -eq 0 ]; then
    echo "✓ order-service配置创建成功"
else
    echo "✗ order-service配置创建失败"
fi

# 创建gateway-service配置
echo "创建gateway-service配置..."
curl -X POST "$NACOS_URL/nacos/v1/cs/configs" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "dataId=gateway-service.yml&group=DEFAULT_GROUP&content=server:
  port: 8080
spring:
  cloud:
    gateway:
      routes:
        - id: customer-service
          uri: lb://customer-service
          predicates:
            - Path=/api/users/**
          filters:
            - StripPrefix=1
        - id: menu-service
          uri: lb://menu-service
          predicates:
            - Path=/api/menu/**
          filters:
            - StripPrefix=1
        - id: order-service
          uri: lb://order-service
          predicates:
            - Path=/api/orders/**
          filters:
            - StripPrefix=1
logging:
  level:
    com.zjgsu.gjh: DEBUG
    org.springframework.cloud.nacos: DEBUG"

if [ $? -eq 0 ]; then
    echo "✓ gateway-service配置创建成功"
else
    echo "✗ gateway-service配置创建失败"
fi

echo ""
echo "配置创建完成！"
echo "您可以在浏览器中访问Nacos控制台查看配置："
echo "URL: http://localhost:8848/nacos"
echo "用户名: nacos"
echo "密码: nacos"
echo ""
echo "要启动所有服务，请运行: docker-compose up -d"
