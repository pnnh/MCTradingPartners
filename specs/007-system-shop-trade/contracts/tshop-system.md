# Contract: 系统店 tshop 扩展

在 schema 2 账本上增加系统店字段。个人店文件忽略这些字段或不得因读取而获得系统语义。

## 文档级

```json5
{
  schemaVersion: 2,
  cashierCopper: 0,
  cashierCapCopper: 512000000, // optional; default hard cap
  restockDay: 0,               // last overworld day applied
  received: [ /* StoredStack */ ],
  categories: [ /* … */ ]
}
```

## 售卖 offer 扩展

```json5
{
  side: "sell",
  item: "minecraft:oak_planks",
  priceUnits: 10,
  supply: "timed",       // unlimited | static | timed | physical
  stock: 0,
  stockCap: 64,          // timed
  restockPerDay: 64,     // timed; default = stockCap
  stacks: []             // only physical
}
```

## 回收 offer 扩展

```json5
{
  side: "buyback",
  item: "minecraft:oak_planks",
  priceUnits: 8,
  quotaMode: "timed",    // static | timed
  quota: 0,
  quotaCap: 64,
  restockPerDay: 64,
  autoList: false
}
```

## 校验

- `cashierCapCopper` ∉ [1, 512000000] → 拒绝保存
- `quotaMode` / `supply` 非法 → 拒绝
- `supply != physical` 且 `stacks` 非空 → 拒绝
- 价格与回收价约束同 006
