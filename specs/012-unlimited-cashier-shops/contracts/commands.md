# Contract: 命令

| 命令 | 权限 | 行为 |
|------|------|------|
| `/mctp open <shopId>` | 生存 | 打开已有店交易；不存在则失败 |
| `/mctp editor <shopId>` | 管理+生存 | 打开编辑；不存在则内存草稿，Save 才写盘 |
| `/mctp delete <shopId>` | 管理+生存 | 弹出二次确认；确认后删文件（可非空） |
| `/mctp delete <shopId> confirm` | 管理（控制台） | 跳过 UI 直接删 |
| `/mctp reloadshops` | 管理 | 重载目录 |

无参 `open` / `editor`：**不注册**。
