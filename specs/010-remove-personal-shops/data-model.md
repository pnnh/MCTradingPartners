# Data Model: 010

## 系统店文档

路径：`mcstorage/mctradingpartners/system/<shopId>.tshop`

| 字段 | 规则 |
|------|------|
| schemaVersion / id / displayName / categories | 保留 |
| cashierCopper / cashierCapCopper / restockDay | 保留 |
| received | **删除**（读忽略、写不输出） |

## 报价行

| 字段 | 规则 |
|------|------|
| supply | `unlimited` \| `static` \| `timed`；缺省 `static` |
| stock / stockCap / restockPerDay | 保留 |
| quotaMode | `static` \| `timed` \| `unlimited` |
| quota / quotaCap | 保留 |
| stacks / autoList | **删除** |
| physical supply | **删除** |

## 删除的实体能力

个人店目录、实物堆出货、已回收列表、自动上架、stock 菜单、店主存取收银台。
