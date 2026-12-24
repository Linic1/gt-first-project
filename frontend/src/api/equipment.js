import request from './request'

// 设备台账相关接口（与 docs/接口清单.md 对应，逐步补齐）
export function listAvailableEquipments() {
  return request.get('/equipments/available')
}

export function health() {
  return request.get('/health')
}
