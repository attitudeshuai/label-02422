# 部署指南

## 快速部�?

### 前置要求
- Docker 20.10+
- Docker Compose 1.29+
- 至少 2GB 可用内存
- 至少 5GB 可用磁盘空间

### 部署步骤

1. 克隆项目
```bash
git clone <repository-url>
cd personal-blog
```

2. 启动服务
```bash
docker-compose up --build -d
```

3. 查看服务状�?
```bash
docker-compose ps
```

4. 查看日志
```bash
# 查看所有服务日�?
docker-compose logs -f

# 查看特定服务日志
docker-compose logs -f backend
docker-compose logs -f mysql
```

5. 验证服务
```bash
# 测试后端健康状�?
curl http://localhost:8080/api/auth/login

# 测试数据库连�?
docker-compose exec mysql mysql -uroot -p123456 -e "SHOW DATABASES;"
```

## 服务说明

### MySQL
- 端口: 3306
- 用户: root
- 密码: 123456
- 数据�? personal_blog
- 数据持久�? mysql-data volume

### Redis
- 端口: 6379
- 数据持久�? redis-data volume

### Backend
- 端口: 8081
- 文件上传目录: backend-uploads volume
- 健康检�? �?0秒检查一�?

## 常见问题排查

### 1. 服务启动失败

#### MySQL 启动失败
```bash
# 查看 MySQL 日志
docker-compose logs mysql

# 常见原因�?
# - 端口 3306 被占�?
# - 数据卷权限问�?
# - 内存不足

# 解决方案�?
# 停止占用端口的服�?
sudo lsof -i :3306
# 或修�?docker-compose.yml 中的端口映射
```

#### Backend 启动失败
```bash
# 查看后端日志
docker-compose logs backend

# 常见原因�?
# - MySQL 未就�?
# - 编译失败
# - 端口 8081 被占�?

# 解决方案�?
# 等待 MySQL 完全启动（约30秒）
docker-compose restart backend
```

### 2. 数据库连接失�?

```bash
# 检�?MySQL 是否运行
docker-compose ps mysql

# 测试数据库连�?
docker-compose exec mysql mysql -uroot -p123456 -e "SELECT 1;"

# 检查网络连�?
docker-compose exec backend ping mysql
```

### 3. 编译错误

```bash
# 清理并重新构�?
docker-compose down
docker-compose build --no-cache backend
docker-compose up -d
```

### 4. 端口冲突

修改 `docker-compose.yml` 中的端口映射�?
```yaml
services:
  backend:
    ports:
      - "8082:8081"  # 改为其他端口
```

### 5. 内存不足

```bash
# 查看 Docker 资源使用
docker stats

# 增加 Docker 内存限制（Docker Desktop�?
# Settings -> Resources -> Memory
```

## 性能优化

### 1. JVM 参数调优

修改 `backend/Dockerfile`�?
```dockerfile
ENTRYPOINT ["java", "-Xms512m", "-Xmx1024m", "-jar", "/app/app.jar"]
```

### 2. MySQL 配置优化

�?`docker-compose.yml` 中添加：
```yaml
mysql:
  command: >
    --default-authentication-plugin=mysql_native_password
    --character-set-server=utf8mb4
    --collation-server=utf8mb4_unicode_ci
    --max_connections=200
    --innodb_buffer_pool_size=256M
```

### 3. Redis 持久化配�?

```yaml
redis:
  command: redis-server --appendonly yes --maxmemory 256mb
```

## 数据备份

### 备份 MySQL 数据
```bash
# 导出数据�?
docker-compose exec mysql mysqldump -uroot -p123456 personal_blog > backup.sql

# 导入数据�?
docker-compose exec -T mysql mysql -uroot -p123456 personal_blog < backup.sql
```

### 备份上传文件
```bash
# 备份文件�?
docker run --rm -v blog_backend-uploads:/data -v $(pwd):/backup alpine tar czf /backup/uploads-backup.tar.gz -C /data .

# 恢复文件�?
docker run --rm -v blog_backend-uploads:/data -v $(pwd):/backup alpine tar xzf /backup/uploads-backup.tar.gz -C /data
```

## 生产环境建议

### 1. 使用环境变量管理敏感信息

创建 `.env` 文件�?
```env
MYSQL_ROOT_PASSWORD=your_secure_password
JWT_SECRET=your_jwt_secret_key
```

修改 `docker-compose.yml`�?
```yaml
mysql:
  environment:
    MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
```

### 2. 启用 HTTPS

使用 Nginx 反向代理�?
```yaml
nginx:
  image: nginx:alpine
  ports:
    - "443:443"
  volumes:
    - ./nginx.conf:/etc/nginx/nginx.conf
    - ./ssl:/etc/nginx/ssl
```

### 3. 配置日志轮转

```yaml
backend:
  logging:
    driver: "json-file"
    options:
      max-size: "10m"
      max-file: "3"
```

### 4. 监控和告�?

使用 Prometheus + Grafana�?
```yaml
prometheus:
  image: prom/prometheus
  volumes:
    - ./prometheus.yml:/etc/prometheus/prometheus.yml

grafana:
  image: grafana/grafana
  ports:
    - "3000:3000"
```

## 更新部署

### 更新代码
```bash
# 拉取最新代�?
git pull

# 重新构建并启�?
docker-compose up --build -d

# 查看更新日志
docker-compose logs -f backend
```

### 滚动更新（零停机�?
```bash
# 构建新镜�?
docker-compose build backend

# 逐个更新容器
docker-compose up -d --no-deps --scale backend=2 backend
docker-compose up -d --no-deps --scale backend=1 backend
```

## 清理和维�?

### 清理未使用的资源
```bash
# 清理停止的容�?
docker container prune

# 清理未使用的镜像
docker image prune -a

# 清理未使用的�?
docker volume prune
```

### 完全重置
```bash
# 停止并删除所有容器、网络、卷
docker-compose down -v

# 重新启动
docker-compose up --build -d
```

## 监控命令

```bash
# 实时查看资源使用
docker stats

# 查看容器详情
docker-compose ps

# 查看网络
docker network ls

# 查看�?
docker volume ls

# 进入容器
docker-compose exec backend bash
docker-compose exec mysql bash
```
