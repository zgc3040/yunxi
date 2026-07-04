# AI 工具使用接入开发文档

## 当前目标

把后台配置的 AI 工具真正接入用户端使用链路：

1. 管理后台维护 AI 工具、表单配置、Prompt 模板、绑定模型。
2. 用户端读取工具配置并动态生成表单。
3. 用户提交表单后，后端根据工具配置渲染 Prompt。
4. 后端按工具绑定模型或默认模型调用 AI 服务。
5. 生成结果写入历史记录，并在用户端展示。

## 已有链路

### 管理后台

- 工具管理：维护工具名称、分类、表单 JSON、Prompt 模板、启用状态、绑定模型。
- 模型管理：维护模型编码、供应商、供应商模型名、接口地址、密钥环境变量名、生成参数、系统提示词、启用状态。

### 用户端

- 首页/模板页读取启用工具。
- 生成页根据 `inputSchema` 动态渲染输入框、文本域、下拉框、数字框。
- 提交后调用 `/api/ai/generate`。
- 生成结果可展示，并写入历史记录。

### 后端

- `AiToolRepository` 读取启用工具。
- `AiGenerateService` 校验用户次数、读取工具、渲染 Prompt、选择模型、调用 AI。
- `RoutingAiProvider` 根据模型供应商路由到 Mock、DeepSeek 或 OpenAI 兼容接口。
- `GenerationRecordRepository` 保存生成记录。

## 表单配置规范

`inputSchema` 必须是 JSON 数组：

```json
[
  {
    "field": "content",
    "label": "原文内容",
    "type": "textarea",
    "required": true,
    "placeholder": "请输入需要改写的内容"
  },
  {
    "field": "style",
    "label": "改写风格",
    "type": "select",
    "required": false,
    "options": ["正式", "口语", "小红书"]
  },
  {
    "field": "wordCount",
    "label": "目标字数",
    "type": "number",
    "required": false
  }
]
```

支持字段类型：

- `input`：单行文本
- `textarea`：多行文本
- `select`：下拉选择，必须配置 `options`
- `number`：数字输入

## Prompt 模板规范

Prompt 模板使用 `{field}` 占位符：

```text
请将下面内容改写为{style}风格，目标字数约{wordCount}字。
原文：{content}
```

后端会用用户输入替换占位符。

## 模型选择规则

生成时模型优先级：

1. 工具绑定的 `model_code`
2. 配置项 `yunxi.ai.default-model-code`
3. 第一个启用模型

如果没有可用模型，生成失败并提示“AI 模型未配置”。

## 模型配置

不要把密钥写入代码，使用环境变量：

```yaml
yunxi:
  ai:
    default-model-code: ${YUNXI_AI_DEFAULT_MODEL_CODE:MOCK_DEFAULT}
    deepseek:
      api-key: ${DEEPSEEK_API_KEY:}
```

常用模型：

- `deepseek-chat`
- `deepseek-reasoner`

后台模型管理支持：

- `MOCK`：开发环境模拟模型，不调用外部服务。
- `DEEPSEEK`：DeepSeek 官方 OpenAI 兼容接口。
- `OPENAI_COMPATIBLE`：OpenAI 兼容接口，可用于通义千问、Moonshot、硅基流动等兼容服务。

模型配置字段：

- `baseUrl`：兼容接口根地址，例如 `https://api.deepseek.com`。
- `apiKeyEnv`：API Key 环境变量名，例如 `DEEPSEEK_API_KEY`。
- `temperature`：模型温度，范围 0 到 2。
- `maxTokens`：最大输出 token。
- `systemPrompt`：模型级系统提示词，会作为 system message 附加到请求中。

## 本轮增强

### 后端

- 生成前按工具 `inputSchema` 校验：
  - 必填字段不能为空
  - `number` 类型必须是数字
  - `select` 类型必须在后台配置的 `options` 内
- 避免前端绕过表单后传入非法参数。

### 用户端

- 生成结果支持复制。
- 支持基于当前输入重新生成。
- 生成成功后刷新用户剩余生成次数。

### 管理后台

- 模型管理新增 OpenAI 兼容供应商。
- 模型管理新增密钥环境变量名、温度、最大 token、系统提示词配置。

## 后续建议

1. 增加流式生成
   - 新增 `/api/ai/generate/stream`
   - 前端逐字显示结果

2. 增加工具试运行
   - 管理后台工具编辑页提供“测试生成”
   - 方便调 Prompt 和模型绑定

3. 增加工具维度生成参数
   - 当前已支持模型维度 `temperature`、`maxTokens`
   - 后续可增加工具维度覆盖项和 `topP`

4. 增加工具版本
   - Prompt 修改后保留旧版本
   - 历史记录保存使用的 Prompt 版本

5. 增加失败重试
   - AI 服务超时时可自动重试一次
   - 失败不扣用户次数

6. 增加敏感词和内容安全
   - 生成前检查输入
   - 生成后检查输出
