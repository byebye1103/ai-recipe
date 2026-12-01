# —— 构建阶段：Node 编译 ——
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# —— 运行阶段：Nginx 托管静态资源并反代后端 ——
FROM nginx:alpine
# templates 目录下的 *.template 由官方镜像 entrypoint 用 envsubst 注入环境变量
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
# 后端地址与 DNS：compose/自定义网络用默认值；默认 bridge 下 docker run 需 -e 覆盖
# 如：-e BACKEND_URL=host.docker.internal:8080 -e RESOLVER=<宿主机DNS或IP>
ENV BACKEND_URL=http://backend:8080
ENV RESOLVER=127.0.0.11
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
