# KCTBluetoothMTK.DEMO 项目完整结构

## 项目概述

这是一个基于 MTK 芯片方案开发的 Android 端蓝牙通信演示项目，核心聚焦于蓝牙设备的 ECT（紧急呼叫/SOS）功能交互。项目包括移动端（Android）、Web前端、Web后端以及数据库层。

## 目录结构

```
KCTBluetoothMTK.DEMO/
├── app/                          # 现有的Android移动应用
├── backend/                      # 新增后端服务
│   ├── package.json             # 后端依赖配置
│   ├── src/
│   │   ├── server.js           # 主服务器文件
│   │   ├── controllers/
│   │   │   └── ectController.js # ECT/SOS控制器
│   │   ├── models/
│   │   │   └── index.js        # 数据库模型定义
│   │   ├── routes/
│   │   │   └── ect.js          # ECT/SOS路由定义
│   │   ├── middleware/
│   │   ├── utils/
│   │   └── tests/
├── frontend/                     # 新增前端应用
│   ├── package.json             # 前端依赖配置
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   │   └── EctPage.js      # ECT/SOS功能页面
│   │   ├── services/
│   │   │   └── ectService.js   # ECT/SOS API服务
│   │   ├── assets/
│   │   ├── styles/
│   │   ├── utils/
│   │   │   └── socket.js       # Socket.IO工具函数
│   │   └── App.js
│   └── public/
├── database/                     # 数据库相关
│   ├── schema/
│   │   └── ect_sos_schema.sql   # 数据库表结构定义
│   ├── migrations/
│   │   └── 001_create_initial_tables.sql # 数据库迁移脚本
│   └── seeds/
│       └── initial_data.sql     # 种子数据
├── PROJECT_STRUCTURE.md          # 当前文档
└── 其他现有的项目文件...
```

## 数据库设计

### 表结构

1. **users表** - 存储用户信息
   - id: 主键
   - username: 用户名
   - email: 邮箱
   - phone_number: 电话号码
   - emergency_contact: 紧急联系人
   - created_at, updated_at: 时间戳

2. **devices表** - 存储设备信息
   - id: 主键
   - device_id: 设备唯一标识
   - device_name: 设备名称
   - user_id: 关联用户ID
   - status: 设备状态
   - last_connected: 最后连接时间

3. **sos_events表** - 存储SOS/ECT事件
   - id: 主键
   - device_id: 设备ID
   - user_id: 用户ID
   - event_type: 事件类型(sos_call, sos_cancel, ect_request, ect_response)
   - additional_text: 附加文本
   - location_lat, location_lng: 位置坐标
   - timestamp: 时间戳
   - status: 事件状态(pending, processed, resolved)

## 后端API

### ECT/SOS相关路由

- `POST /api/ect/send-ect-text` - 发送ECT附加文本
- `POST /api/ect/cancel-sos` - 取消SOS/ECT事件
- `GET /api/ect/events/:deviceId` - 获取特定设备的SOS事件
- `PUT /api/ect/event/:id/status` - 更新SOS事件状态

## 前端功能

### ECT/SOS控制面板

- 显示设备连接状态
- 输入并发送ECT附加文本
- 取消SOS/ECT事件
- 实时显示状态更新
- 错误处理和反馈

## 技术栈

### 后端
- Node.js + Express - Web框架
- MySQL - 数据库
- Sequelize - ORM
- Socket.IO - 实时通信
- JWT - 身份验证

### 前端
- React - UI框架
- Material-UI - UI组件库
- Axios - HTTP客户端
- Socket.IO Client - 实时通信

### 数据库
- MySQL - 关系型数据库
- SQL - 查询语言

## 运行说明

### 后端
```bash
cd backend
npm install
npm run dev
```

### 前端
```bash
cd frontend
npm install
npm start
```

### 数据库
```bash
# 创建数据库并运行迁移脚本
mysql -u root -p < database/migrations/001_create_initial_tables.sql
# 插入种子数据
mysql -u root -p < database/seeds/initial_data.sql
```

## 核心业务流程

1. 用户在前端界面输入ECT附加文本
2. 前端向后端发送请求
3. 后端创建SOS事件并存储到数据库
4. 通过Socket.IO实时更新状态
5. 用户可以随时取消SOS/ECT事件
6. 所有事件历史可在数据库中查询
