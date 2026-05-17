# PostgreSQL + pgvector 部署指南

## 一、服务器上安装 pgvector（Docker 方式）

### 1. 停止并删除旧容器（如果有）
```bash
docker stop postgres
docker rm postgres
```

### 2. 拉取带 pgvector 的镜像
```bash
docker pull ankane/pgvector:latest
```

### 3. 创建并启动容器
```bash
docker run -d \
  --name postgres \
  -e POSTGRES_USER=root \
  -e POSTGRES_PASSWORD=你的密码 \
  -e POSTGRES_DB=ai_test \
  -p 5432:5432 \
  -v /data/postgres:/var/lib/postgresql/data \
  ankane/pgvector:latest
```

### 4. 验证 pgvector 是否安装成功
```bash
docker exec -it postgres psql -U root -d ai_test -c "CREATE EXTENSION IF NOT EXISTS vector;"
docker exec -it postgres psql -U root -d ai_test -c "SELECT * FROM pg_extension WHERE extname = 'vector';"
```

---

## 二、非 Docker 安装（Linux）

```bash
# Ubuntu/Debian
sudo apt-get update
sudo apt-get install -y postgresql-16-pgvector

# 或者从源码编译
git clone --branch v0.7.4 https://github.com/pgvector/pgvector.git
cd pgvector
make
sudo make install
```

---

## 三、连接信息

| 配置项 | 值 |
|--------|-----|
| 地址 | 你的服务器IP |
| 端口 | 5432 |
| 数据库 | ai_test |
| 用户名 | root |
| 密码 | 你设置的密码 |

---

## 四、Spring Boot 连接配置

修改 `application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:postgresql://你的服务器IP:5432/ai_test?ssl=false
    username: root
    password: 你的密码
    driver-class-name: org.postgresql.Driver
```
