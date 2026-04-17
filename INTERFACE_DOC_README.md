# HTTP接口文档系统

## 功能概述

本系统提供了HTTP接口文档的自动生成和调用链路可视化功能，帮助开发人员快速了解系统的接口结构和依赖关系。

### 核心功能

1. **接口列表展示** - 展示系统中所有的HTTP接口信息
2. **接口搜索筛选** - 支持按接口名称、类名、版本、HTTP方法进行搜索和筛选
3. **接口详情查看** - 查看接口的详细信息，包括参数、返回值等
4. **调用链路可视化** - 以图形化方式展示接口的调用链路和依赖关系

## 技术架构

### 后端技术栈
- Spring Boot 2.4.13
- MyBatis-Plus 3.5.3.1
- MySQL 8.0.23

### 前端技术栈
- Vue.js 3.x
- Element Plus
- AntV G6（调用链路可视化）
- Axios

## 部署说明

### 1. 前置条件
- JDK 8+
- MySQL 8.0+
- Maven 3.6+

### 2. 数据库配置
确保数据库中已存在以下表：
- `method_info` - 方法信息表
- `method_call` - 方法调用关系表

### 3. 构建项目
```bash
mvn clean package
```

### 4. 启动服务
```bash
java -jar app/target/app-1.0-SNAPSHOT.jar
```

### 5. 访问界面
启动成功后，访问以下地址：
```
http://localhost:8090/
```

## 使用指南

### 1. 查看接口列表
- 打开浏览器访问 `http://localhost:8090/`
- 系统会自动加载所有HTTP接口列表
- 可以看到接口的总数、版本数等统计信息

### 2. 搜索和筛选
- **关键词搜索**：在搜索框中输入接口名称或类名
- **版本筛选**：选择特定版本查看该版本的接口
- **HTTP方法筛选**：选择GET、POST、PUT、DELETE等HTTP方法

### 3. 查看接口详情
- 点击任意接口卡片
- 弹出详情对话框，显示接口的完整信息
- 包括类名、方法名、签名、返回类型等

### 4. 查看调用链路
- 在接口详情对话框中，自动显示调用链路图
- 图形化展示接口调用的上下游关系
- 支持拖拽、缩放等交互操作

## API接口文档

### 1. 获取接口列表
```
GET /api/interfaces
```

**参数：**
- `version` (可选) - 版本号
- `keyword` (可选) - 搜索关键词

**响应示例：**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": "1",
      "className": "com.example.controller.UserController",
      "methodName": "getUser",
      "signature": "(Long)",
      "returnType": "User",
      "httpMethod": "GET",
      "version": "v1.0.0"
    }
  ]
}
```

### 2. 获取接口详情
```
GET /api/interfaces/{className}/{methodName}
```

**参数：**
- `className` - 类名
- `methodName` - 方法名
- `version` (可选) - 版本号

### 3. 获取调用链路
```
GET /api/interfaces/{className}/{methodName}/call-chain
```

**参数：**
- `className` - 类名
- `methodName` - 方法名
- `version` (可选) - 版本号

**响应示例：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "rootMethod": "com.example.controller.UserController.getUser",
    "nodes": [
      {
        "id": "com.example.controller.UserController.getUser",
        "methodName": "UserController.getUser",
        "level": 0,
        "type": "entry"
      }
    ],
    "edges": [
      {
        "source": "com.example.controller.UserController.getUser",
        "target": "com.example.service.UserService.getUser",
        "label": "calls"
      }
    ]
  }
}
```

### 4. 获取版本列表
```
GET /api/interfaces/versions
```

**响应示例：**
```json
{
  "code": 200,
  "message": "success",
  "data": ["v1.0.0", "v1.1.0", "v2.0.0"]
}
```

## 注意事项

1. **数据准备**：使用本系统前，需要先通过JAR分析功能生成方法调用关系数据
2. **性能优化**：调用链路可视化默认最多展示5层深度，避免数据量过大
3. **浏览器兼容**：建议使用Chrome、Firefox、Edge等现代浏览器
4. **网络安全**：生产环境建议配置HTTPS和安全认证

## 故障排查

### 1. 接口列表为空
- 检查数据库连接是否正常
- 确认`method_info`表中有数据
- 查看后端日志是否有错误信息

### 2. 调用链路图不显示
- 检查`method_call`表是否有数据
- 确认浏览器控制台是否有JavaScript错误
- 检查网络请求是否成功

### 3. 页面无法访问
- 确认服务已启动
- 检查端口8090是否被占用
- 查看防火墙设置

## 后续优化

1. **性能优化**
   - 添加接口列表分页功能
   - 实现调用链路数据缓存
   - 优化大数据量下的渲染性能

2. **功能增强**
   - 添加接口导出功能（Swagger、Markdown等）
   - 支持接口在线测试
   - 添加接口变更历史记录

3. **用户体验**
   - 支持暗黑模式
   - 添加接口收藏功能
   - 支持自定义主题配色
