import request, { TOKEN_KEY, TENANT_ID } from '@/utils/request'

/**
 * AI 能力接口 —— 直接复用 yudao 已封装的 AI Agent 平台（ai1 模块），
 * 不重复造轮子：可用 Agent、会话、流式消息。
 */

/** 可用 Agent 精简列表：启用，且已公开或属于自己 */
export const getUsableAgents = () => {
  return request.get({ url: '/ai/agent/simple-list' })
}

/** 创建【我的】会话，返回会话编号 */
export const createAiSession = (agentId) => {
  return request.post({ url: '/ai/session/create-my', data: { agentId } })
}

/** 获得会话消息列表（切换历史会话时回显） */
export const getAiSessionMessages = (sessionId) => {
  return request.get({ url: '/ai/session/message/my-list', params: { sessionId } })
}

/** 解析 SSE 数据块：event + data */
function parseSseBlock(block) {
  const lines = block.split('\n')
  let event = 'message'
  const dataLines = []
  for (const line of lines) {
    if (line.startsWith('event:')) {
      event = line.slice(6).trim()
    } else if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).replace(/^ /, ''))
    }
  }
  return { event, data: dataLines.join('\n') }
}

/**
 * 流式发送消息（SSE）
 * 事件说明见后端 AiSessionStreamEventEnum：
 * stream 结果流标识 / delta 文本增量 / refs 引用 / usage 用量 / ping 心跳 / done 结束 / error 失败
 *
 * @param {Object} options
 * @param {Number} options.sessionId 会话编号
 * @param {String} options.content 提问内容
 * @param {AbortSignal} options.signal 取消信号
 * @param {(event: String, data: any) => void} options.onEvent 事件回调
 */
export async function sendAiMessageStream({ sessionId, content, signal, onEvent }) {
  const token = localStorage.getItem(TOKEN_KEY)
  const response = await fetch('/admin-api/ai/session/message/send-stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
      'tenant-id': String(TENANT_ID),
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: JSON.stringify({ sessionId, content }),
    signal
  })

  // 非流式响应（参数校验、权限、模型未配置等）按 JSON 错误处理
  const contentType = response.headers.get('content-type') || ''
  if (!response.ok || !contentType.includes('text/event-stream')) {
    let msg = `AI 请求失败（HTTP ${response.status}）`
    try {
      const result = await response.json()
      if (result?.msg) msg = result.msg
    } catch {
      // 非 JSON 响应沿用默认提示
    }
    throw new Error(msg)
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    // SSE 以空行分隔事件；兼容 \r\n
    let index = buffer.indexOf('\n\n')
    while (index !== -1) {
      const block = buffer.slice(0, index).replace(/\r/g, '')
      buffer = buffer.slice(index + 2)
      if (block.trim()) {
        const { event, data } = parseSseBlock(block)
        let parsed = data
        if (data) {
          try {
            parsed = JSON.parse(data)
          } catch {
            parsed = data
          }
        }
        onEvent(event, parsed)
      }
      index = buffer.indexOf('\n\n')
    }
  }
}
