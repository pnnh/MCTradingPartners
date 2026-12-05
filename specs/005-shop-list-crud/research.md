# Research: 005-shop-list-crud

## R1 — 无 shopId 入口

- **Decision**: `/mctp editor`、`/mctp editor personal`、`/mctp editor system`、`/mctp editor personal <player>` 在缺少 shopId 时 S2C 打开列表而非失败。
- **Rationale**: 规格明确；与 004 带 id 路径并存。
- **Alternatives**: 强制 shopId（已否）。

## R2 — 列表数据通道

- **Decision**: C2S `ListShopsRequest(scope, ownerUuid?)` → 服务端鉴权 → S2C 条目列表（shopId + offerCount）；创建/删除各用 C2S + 回执/刷新列表。
- **Rationale**: 与 Save/Open 一致，客户端不扫盘。
- **Alternatives**: 打开时一次性塞进 OpenEditor（无法增删）。

## R3 — 删除守卫

- **Decision**: 服务端加载 `.tshop` 计 offers 总和；>0 拒绝；=0 二次确认后删文件。客户端预检可提示，非权威。
- **Rationale**: 不可逆；规格要求。
- **Alternatives**: 强制清空分类按钮代删（仍需删文件能力）。

## R4 — 新建后行为

- **Decision**: 新建成功后直接 OpenEditor（进入编辑），并可选刷新列表。
- **Rationale**: 最短路径完成「无店 → 可编辑」。
- **Alternatives**: 仅刷新列表再手点打开。
