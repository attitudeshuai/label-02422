# 快速启动指�?

## 一键启�?

```bash
# 1. 进入项目目录
cd personal-blog

# 2. 启动所有服�?
docker-compose up --build -d

# 3. 等待服务启动（约1-2分钟�?
# 查看启动日志
docker-compose logs -f backend
```

## 验证服务

```bash
# 测试登录接口
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

## 测试账号

### 管理�?
- 用户名：`admin`
- 密码：`admin123`

### 普通用�?
- 用户名：`user`
- 密码：`user123`

## 常用命令

```bash
# 查看服务状�?
docker-compose ps

# 查看日志
docker-compose logs -f

# 停止服务
docker-compose down

# 重启服务
docker-compose restart

# 清理所有数�?
docker-compose down -v
```

## 访问地址

- 后端 API: http://localhost:8080
- MySQL: localhost:3306
- Redis: localhost:6379

## 下一�?

查看完整文档�?
- [README.md](README.md) - 完整项目说明
- [backend/docs/API_TEST.md](backend/docs/API_TEST.md) - API 测试文档
- [backend/docs/DEPLOYMENT.md](backend/docs/DEPLOYMENT.md) - 部署指南

## 遇到问题�?

1. 确保 Docker �?Docker Compose 已安�?
2. 确保端口 8081�?306�?379 未被占用
3. 查看 [backend/docs/DEPLOYMENT.md](backend/docs/DEPLOYMENT.md) 故障排查章节
