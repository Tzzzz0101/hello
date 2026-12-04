# RESTful 接口规范（小组统一约定）

> 模块③ 负责接口规范与联调，本文档对 ①②③ 三个模块同时生效。ApiFox 可直接导入 `docs/apifox/cms-ops-openapi.json`（OpenAPI 3.0）。

## 1. 路径与命名

| 规则 | 示例 |
|---|---|
| 资源用**复数名词**，全小写，多个单词用 `-` 连接 | `/articles`、`/login-logs`、`/ops/logs` |
| 层级关系体现在路径上 | `/roles/{id}/permissions`、`/users/{id}/roles` |
| 动词只出现在**状态流转**上，用子资源表达 | `PUT /articles/{id}/submit`、`PUT /articles/{id}/audit` |
| 分页、排序、过滤一律用 query 参数，不做 `/page/1` 这类路径 | `GET /ops/logs?page=1&size=10&module=文章管理` |

## 2. 方法与语义

| 方法 | 语义 | 幂等 | 本项目用法 |
|---|---|---|---|
| GET | 查询，不改变服务端状态 | 是 | 列表、详情、导出、统计 |
| POST | 新增 | 否 | `POST /articles`、`POST /users` |
| PUT | 全量更新 / 状态流转 | 是 | `PUT /articles/{id}`、`PUT /articles/{id}/publish` |
| DELETE | 删除（逻辑删除） | 是 | `DELETE /articles/{id}`、`DELETE /ops/logs`（批量，body 传 id 数组） |

约定：批量操作复用集合路径 + 请求体传数组，不新增 `/batch` 路径；导出用 `GET .../export` 并返回 `text/csv`。

## 3. 统一返回体

```json
{ "code": 200, "message": "操作成功", "data": {}, "success": true }
```

| code | 含义 | 触发场景 |
|---|---|---|
| 200 | 成功 | 正常返回 |
| 400 | 参数错误 | JSR-303 校验失败、业务规则不允许（如“只有草稿可以提交审核”） |
| 401 | 未登录 / 登录失败 | 拦截器判定 session 无 `loginUser`；口令错误、账号禁用、失败次数超限 |
| 403 | 无权限 | `@RequirePerm` 校验不通过 |
| 404 | 资源不存在 | id 查不到 |
| 405 | 方法不支持 | 路径存在但 HTTP 方法不匹配 |
| 500 | 系统异常 | 兜底，对外只返回“系统繁忙，请稍后重试”，堆栈写日志 |

HTTP 状态码与 `code` 保持一致；校验类错误在 `message` 中按字段顺序拼接，便于前端直接展示。

## 4. 分页与排序

请求：`page`（从 1 开始，`<1` 归一到 1）、`size`（默认 10，上限 100）、`orderBy`、`orderDir=asc|desc`。

响应：

```json
{ "page": 1, "size": 10, "total": 42, "pages": 5, "records": [] }
```

排序字段**只接受白名单**（`QueryWrapperBuilder.applySort`），非法值静默回落到默认列，不报错也不拼接用户输入，避免 `ORDER BY` 注入。

## 5. 过滤与模糊查询

- 精确过滤用一字段一参数（`module`、`status`、`username`）；
- 模糊查询统一参数名 `keyword`，服务端转义 `% _ \` 后再拼 `LIKE`；
- 时间区间用 `begin`/`end`，格式 `yyyy-MM-dd`（`@DateTimeFormat(iso = DATE)`）；
- 多条件之间是 AND，同一字段多值用逗号分隔（如 `status=DRAFT,PENDING`）。

## 6. 错误示例

```json
// 400 校验失败
{ "code": 400, "message": "文章标题不能为空；分类不能为空", "data": null, "success": false }

// 403 越权
{ "code": 403, "message": "没有操作权限：article:audit", "data": null, "success": false }

// 404 资源不存在
{ "code": 404, "message": "文章不存在，编号=999999", "data": null, "success": false }
```

## 7. ApiFox 联调

1. 导入 `docs/apifox/cms-ops-openapi.json`（项目 → 导入 → OpenAPI）；
2. 环境变量：`baseUrl = http://localhost:8080/emp-mis`、`username = admin`、`password = 123456`；
3. 前置脚本（目录级）自动登录并保存 Cookie：

```javascript
const res = await axios.post(pm.environment.get('baseUrl') + '/login',
    { username: pm.environment.get('username'), password: pm.environment.get('password') });
pm.test('登录成功', () => pm.expect(res.data.code).to.equal(200));
```

4. 每个用例至少三条断言：HTTP 状态、`code`、关键业务字段；
5. 回归记录导出为 CSV 存入 `docs/evidence/`。

> 说明：本机未安装 ApiFox 客户端，接口清单以 OpenAPI 文件交付（可直接导入），批量回归用 `scripts/ops-test.ps1`（HttpClient + CookieContainer）执行，45 条用例全部通过。