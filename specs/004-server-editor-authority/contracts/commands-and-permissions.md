# Contract: 命令与权限

## 命令

```text
/mctp editor <shopId>
/mctp editor personal <shopId>
/mctp editor personal <player> <shopId>
/mctp editor system <shopId>
/mctp reloadshops
```

| 调用 | 所需权限 | 行为 |
|------|----------|------|
| `editor <shopId>` / `editor personal <shopId>` | 无（登录玩家） | 打开/创建**自己的** personal 店 |
| `editor personal <player> <shopId>` | ≥ `upload_permission_level`（宜改名为 `manage_permission_level` 或文档说明） | 打开/创建该玩家 personal 店 |
| `editor system <shopId>` | ≥ 管理 level | 打开/创建系统店 |
| `reloadshops` | ≥ 管理 level | 重载新根下目录缓存（若有） |

- 非玩家执行 `editor` → 失败（player only）。
- 非法 shopId / 无法解析 player → 失败，不写盘。
- **本 feature 不提供**无 shopId 的列表入口。

## 移除

- `/mctp_client`（及一切客户端旁路打开编辑器命令）MUST 移除。

## 文案

- 拒绝 system / 代管时 MUST 有明确失败消息。
- README：数据根、`mcstorage/mctradingpartners`、命令表、手工迁移旧文件说明。
