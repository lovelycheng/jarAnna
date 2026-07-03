# 基于注解的服务类型识别功能

## 功能概述

本功能实现了基于类文件注解信息的服务类型识别，能够自动识别类是否为Controller、Facade等服务类型，提高代码分析的准确性和智能化水平。

## 核心特性

### 1. 支持的服务类型

| 服务类型 | 识别注解 | 说明 |
|---------|---------|------|
| **CONTROLLER** | @RestController, @Controller | Spring MVC控制器 |
| **FACADE** | @Service, @DubboService | 服务门面/Dubbo服务 |
| **REPOSITORY** | @Repository | 数据访问层 |
| **COMPONENT** | @Component | Spring组件 |
| **API** | @Api | Swagger API文档 |
| **OTHER** | 其他注解 | 其他服务类型 |
| **UNKNOWN** | 无注解 | 未知类型 |

### 2. 注解识别优先级

当一个类有多个注解时，按照以下优先级识别：
1. **CONTROLLER** - 最高优先级
2. **FACADE**
3. **REPOSITORY**
4. **COMPONENT**
5. **API**
6. **OTHER**
7. **UNKNOWN** - 最低优先级

## 技术实现

### 1. 架构设计

```
┌─────────────────┐
│  ClassParser    │ ASM字节码解析
└────────┬────────┘
         │
         ├──> visitAnnotation() 收集注解
         │
         ├──> ServiceType.fromAnnotations() 判断类型
         │
         └──> ClassInfo 存储结果
              ├── serviceType: String
              └── annotations: String (JSON)
```

### 2. 核心类说明

#### ServiceType 枚举
- **位置**: `com.example.jaranalyzer.model.enums.ServiceType`
- **功能**: 定义服务类型和注解识别规则
- **方法**: `fromAnnotations(List<String> annotations)` - 根据注解列表判断服务类型

#### ClassParser 类
- **位置**: `com.example.jaranalyzer.parser.ClassParser`
- **新增方法**: `visitAnnotation()` - ASM访问者方法，收集类上的注解
- **修改方法**: `getClassInfo()` - 设置注解列表和服务类型

#### ClassInfo 模型
- **新增字段**:
  - `serviceType` - 服务类型（CONTROLLER/FACADE/等）
  - `annotations` - 注解列表（JSON格式存储）

### 3. 数据库变更

#### 新增字段
```sql
ALTER TABLE class_info
ADD COLUMN service_type VARCHAR(32) DEFAULT 'UNKNOWN' COMMENT '服务类型',
ADD COLUMN annotations TEXT COMMENT '类上的注解列表（JSON格式存储）';

CREATE INDEX idx_service_type ON class_info(service_type);
```

## 使用方法

### 1. 数据库迁移

执行SQL脚本：
```bash
mysql -u username -p database_name < database/src/main/resources/db_alter_class_info.sql
```

### 2. 重新分析JAR包

由于数据库结构变更，需要重新分析JAR包以获取服务类型信息：
```java
coreService.analyzeCodeRepository(repositoryId, branch, "BOOT-INF/classes", "com.smart");
```

### 3. 查询服务类型

```java
// 查询所有Controller类
LambdaQueryWrapper<ClassInfo> wrapper = new LambdaQueryWrapper<>();
wrapper.eq(ClassInfo::getServiceType, "CONTROLLER");
List<ClassInfo> controllers = classInfoMapper.selectList(wrapper);

// 查询特定类的注解信息
ClassInfo classInfo = classInfoMapper.selectById(classId);
List<String> annotations = gson.fromJson(classInfo.getAnnotations(), List.class);
```

### 4. 前端展示

可以在前端界面中添加服务类型筛选功能：
```javascript
// 按服务类型筛选接口
const response = await axios.get('/api/interfaces', {
    params: {
        serviceType: 'CONTROLLER'
    }
});
```

## 扩展性设计

### 1. 添加新的服务类型

在 `ServiceType` 枚举中添加新类型：
```java
WEBSOCKET("WEBSOCKET", "WebSocket Endpoint", 
    new String[]{"javax.websocket.server.ServerEndpoint"}),
```

### 2. 自定义注解识别规则

修改 `ServiceType.fromAnnotations()` 方法，添加自定义识别逻辑：
```java
public static ServiceType fromAnnotations(List<String> annotations) {
    // 自定义识别逻辑
    for (String annotation : annotations) {
        if (annotation.contains("CustomAnnotation")) {
            return CUSTOM_TYPE;
        }
    }
    // 默认识别逻辑
    // ...
}
```

### 3. 支持注解属性解析

如需解析注解属性（如@RequestMapping的value），可扩展 `visitAnnotation()` 方法：
```java
@Override
public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
    return new AnnotationVisitor(Opcodes.ASM9) {
        @Override
        public void visit(String name, Object value) {
            // 解析注解属性
        }
    };
}
```

## 测试验证

### 1. 单元测试

运行测试类：
```bash
mvn test -Dtest=ClassParserAnnotationTest
```

### 2. 集成测试

使用实际的Spring Boot应用进行测试：
```java
@SpringBootTest
public class ServiceTypeIntegrationTest {
    @Test
    public void testRealController() {
        // 测试实际的Controller类
        byte[] classBytes = loadClass("com/example/controller/UserController.class");
        ClassInfo classInfo = classParser.parseClass(classBytes);
        assertEquals("CONTROLLER", classInfo.getServiceType());
    }
}
```

## 性能影响

### 1. 解析性能
- **注解解析开销**: 约增加5-10%的类解析时间
- **内存开销**: 每个类增加约100-500字节（注解列表）

### 2. 存储开销
- **数据库存储**: 每条记录增加约100-500字节
- **索引开销**: 新增一个索引字段

## 注意事项

1. **数据库迁移**: 必须先执行数据库变更脚本，否则会报错
2. **重新分析**: 已有数据需要重新分析才能获取服务类型信息
3. **注解完整性**: 只能识别编译时保留的注解（@Retention(RUNTIME)或@Retention(CLASS)）
4. **优先级规则**: 多个注解时按优先级识别，不会同时标记多个类型

## 未来优化方向

1. **注解属性解析**: 支持解析注解的属性值（如@RequestMapping的path）
2. **方法级注解**: 识别方法上的注解（如@GetMapping、@PostMapping）
3. **自定义规则**: 支持用户自定义服务类型识别规则
4. **机器学习**: 基于代码特征自动识别服务类型
5. **可视化展示**: 在前端界面中展示服务类型统计和分布

## 相关文档

- [数据库表结构](../database/src/main/resources/db_schema.sql)
- [数据库变更脚本](../database/src/main/resources/db_alter_class_info.sql)
- [单元测试](../parser/src/test/java/com/example/jaranalyzer/parser/ClassParserAnnotationTest.java)
