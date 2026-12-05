# Research: 004-server-editor-authority

## R1 — 数据根路径

- **Decision**: `FMLPaths.GAMEDIR` + 硬编码 `mcstorage/mctradingpartners/`；其下 `system/` 与 `personal/<uuid>/`。不按 world 隔离。
- **Rationale**: 运维备份/替换独立于 world；与用户其它模组 `mcstorage/` 约定一致；同实例多世界共享可接受。
- **Alternatives**: `config/`（003 默认，已否）；`world/data/`（跟档但不利跨 world 运维）。

## R2 — 打开与保存通道

- **Decision**: 打开 = 服务端鉴权 → load/create → S2C 下发 scope/owner/shopId + `.tshop` 文本；保存 = C2S 提交全文 → 服务端再鉴权 → 原子写 → S2C 回执。客户端无权威本地 `.tshop`。
- **Rationale**: 专用服上客户端文件系统不是服盘；权限必须每次写时校验（防掉 OP 后脏界面写穿）。
- **Alternatives**: 保留本地草稿+Upload（与规格冲突）；仅单机 NIO 直写（多人失效）。

## R3 — 命令与默认值

- **Decision**:
  - `/mctp editor personal <shopId>` — 自己的店（全体玩家，命令树对 editor 子树放宽：personal 自用无需管理权限）。
  - `/mctp editor personal <player> <shopId>` — 代管（需管理权限）。
  - `/mctp editor system <shopId>` — 系统店（需管理权限）。
  - 若只写 `/mctp editor <shopId>`：默认 `personal` + 自己（文档写明）。
  - 本 feature **要求 shopId**；缺省则失败提示（列表 UI → 005）。
- **Rationale**: 类型在前消歧义；默认 personal 对普通玩家安全。
- **Alternatives**: shopId 在前（易与 shopType 混淆）。

## R4 — 玩家解析

- **Decision**: `<player>` 先按在线名（忽略大小写）匹配；否则若为合法 UUID 则用之；否则失败。不建「猜离线名」目录。
- **Rationale**: 避免静默写错 UUID；与假设一致。
- **Alternatives**: usercache 离线解析（可后置增强）。

## R5 — 移除 Upload / mctp_client / 旧路径配置

- **Decision**: 删除客户端 Upload 按钮与 `UploadShopPayload` 旧「上传」语义（由 `SaveShopPayload` 取代）；注销 `/mctp_client`；`TradingConfig` 的 `local_root`/`server_root` 废弃，改文档指向 `mcstorage/...`；`/mctp reloadshops` 扫描新根（system + 全部 personal）。
- **Rationale**: 单一真相源。
- **Alternatives**: 兼容读旧目录（规格：手工迁移，不做自动搬家）。

## R6 — 与 003 模型关系

- **Decision**: 继续 `SystemShop` / `TshopCodec`；路径与权限层新建，不改 schema。
- **Rationale**: 003 已交付编解码与编辑 UI。
