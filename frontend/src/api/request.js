import axios from 'axios'
import { ElMessage } from 'element-plus'

// 真实后端模式请求封装：统一响应 { code, message, data }，code=0 成功
const request = axios.create({ baseURL: '/api', timeout: 15000 })

request.interceptors.request.use(config => {
  const token = localStorage.getItem('les_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})
request.interceptors.response.use(
  response => {
    if (response.config.responseType === 'blob') return response.data
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code !== 0) {
        const err = new Error(body.message || '请求失败')
        if (!response.config.silent) ElMessage.error(err.message)
        return Promise.reject(err)
      }
      return body.data
    }
    return body
  },
  error => {
    const msg = error.response?.data?.message || (error.code === 'ECONNABORTED' ? '请求超时' : '无法连接后端服务（请确认 Spring Boot 已在 8080 端口启动，或切回演示模式）')
    if (!error.config?.silent) ElMessage.error(msg)
    return Promise.reject(new Error(msg))
  }
)
export default request
