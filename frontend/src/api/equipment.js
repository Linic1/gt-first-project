// 兼容旧引用：统一走 API 门面（演示/真实双模式）
import { api } from './index'
export const listEquipments = params => api.equipmentPage(params)
export const listAvailableEquipments = () => api.equipmentPage({ page: 1, size: 100, status: 'AVAILABLE' })
