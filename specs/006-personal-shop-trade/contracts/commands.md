# Contract: 命令与模式

## 生存模式

`/mctp` 下全部子命令（含已有 `editor` 与 `reloadshops`）在执行玩家不是生存模式时失败，提示仅生存模式可用，不写盘。

交易相关网络包同样检查。客户端可以提前提示，服务端结果为准。

## 购买命令

```text
/mctp open
/mctp open personal
/mctp open personal <shopId>
/mctp open personal <player|uuid>
/mctp open personal <player|uuid> <shopId>
/mctp open system
/mctp open system <shopId>
```

| 调用 | 结果 |
|------|------|
| 无参、`personal`、`personal <shopId>` | 自己的个人店只读列表，或打开购买界面 |
| `personal <玩家>`、再带 shopId | 该玩家的个人店。可买可卖，不可提取、存入、上架 |
| `system` 任意形式 | 拒绝。说明系统店交易尚未开放 |

无 shopId 时列表只展示已有店，不提供新建和删除。

店不存在、shopId 非法、玩家名无法解析：失败，不创建空店。

## 编辑命令

行为保持 005，并加上生存模式限制。个人店的保存改为账本补丁，见 [trade.md](./trade.md)。
