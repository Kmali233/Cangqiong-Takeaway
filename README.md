# sky-take-out


#### 介绍
苍穹外卖的代码实现，基于Spring Boot + Vue3的前后端分离外卖平台系统，包含商家端和用户端功能，实现了外卖点餐、订单管理、商品管理、配送管理等核心业务。


#### 软件架构
软件架构说明
- **后端技术栈**：Spring Boot 2.7.3 + MyBatis + MySQL + Redis + Maven
- **前端技术栈**：Vue3 + Element Plus + Axios
- **部署架构**：Nginx反向代理 + Tomcat容器


#### 安装教程

1.  克隆项目到本地：`git clone https://gitee.com/yourusername/sky-take-out.git`
2.  配置数据库：创建MySQL数据库`sky_take_out`，执行项目中的SQL脚本
3.  配置Redis：确保Redis服务正常运行
4.  启动后端服务：运行`sky-server`模块中的`SkyApplication.java`
5.  启动前端服务：进入`nginx-1.20.2/html/sky`目录，启动Nginx服务

#### 使用说明

1.  商家端访问：`http://localhost:8080/backend/page/login/login.html`
2.  用户端访问：`http://localhost:8080/front/page/login.html`
3.  默认账号：admin/123456（商家端），用户端需要注册

