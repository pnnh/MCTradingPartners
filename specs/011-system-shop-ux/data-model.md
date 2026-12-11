# Data Model: 011

无持久化模型变更。客户端会话态：

| 状态 | 含义 |
|------|------|
| 编辑器 `selectedOfferId` | 右键或单击选中的报价；策略与数字框绑定它 |
| 交易 `selected` + `side` | 决定摘要与 Buy/Sell 启用 |

字段读写仍用现有 `ShopOffer`：`supply`/`stock`/`stockCap`/`restockPerDay`、`quotaMode`/`quota`/`quotaCap`。
