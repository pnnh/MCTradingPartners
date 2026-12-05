# Data Model: 004 服务端权威编辑

## 路径实体

| 概念 | 说明 |
|------|------|
| ModDataRoot | `<GAMEDIR>/mcstorage/mctradingpartners` |
| SystemDir | `{ModDataRoot}/system` |
| PersonalDir | `{ModDataRoot}/personal/{ownerUuid}` |
| ShopFile | `{SystemDir\|PersonalDir}/{shopId}.tshop` |

`shopId`：`^[A-Za-z0-9_-]+$`，无 `/` `\`。

## ShopScope

| 值 | 目录 | 谁可打开/保存 |
|----|------|----------------|
| `system` | `system/` | 管理权限（permission ≥ 配置 level） |
| `personal` | `personal/{ownerUuid}/` | 所有者 **或** 管理权限 |

## EditorTarget（打开/保存载荷逻辑）

| 字段 | 说明 |
|------|------|
| scope | `system` \| `personal` |
| ownerUuid | personal 必填；system 为空 |
| shopId | 合法 id |
| tshopText | 打开时服务端下发；保存时客户端提交 |

## SystemShop（沿用 003）

无 schema 变更。personal 店**不以文件内用户名为权威**；所有者以目录 UUID 为准（可选在文件内冗余 `ownerUuid` 供校验，非本 feature 强制）。

## 权限判定（ShopAccess）

输入：操作者、scope、目标 ownerUuid（personal）、配置 permission level。

| 操作 | 规则 |
|------|------|
| 打开/保存 system | `hasPermission(level)` |
| 打开/保存 personal 且 owner==自己 | 允许（任意在线玩家） |
| 打开/保存 personal 且 owner≠自己 | 仅 `hasPermission(level)` |
| 创建空店 | 与打开相同 |

掉权后：下一次保存/打开按**当前**权限重算。

## 状态：EditorSession（客户端）

| 字段 | 说明 |
|------|------|
| scope / ownerUuid / shopId | 当前目标 |
| shop | 内存 SystemShop |
| dirty | 本地未确认保存成功 |

保存成功回执 → dirty=false。失败 → 保持 dirty。

## 生命周期

```text
/mctp editor … 
  → 服务端鉴权 + load|create 
  → S2C OpenEditor(正文) 
  → 客户端 Session 
  → 编辑（脏） 
  → Save C2S 
  → 服务端鉴权 + 原子写 
  → S2C 回执
```
