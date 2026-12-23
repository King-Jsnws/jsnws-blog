import CryptoJS from 'crypto-js'
import { apiBase, TOKEN_KEY } from '@/api/config'

// 与 vates-server AesUtil / vates-ui-v3 utils/constant.js 保持一致
const AES_KEY = 'sarasarasarasara'

/** AES/ECB/PKCS7 加密密码，输出做 /→_、+→- 替换，与博客登录完全一致 */
export function encryptPassword(plain) {
  const encrypted = CryptoJS.AES.encrypt(plain, CryptoJS.enc.Utf8.parse(AES_KEY), {
    mode: CryptoJS.mode.ECB,
    padding: CryptoJS.pad.Pkcs7
  }).toString()
  return encrypted.replace(/\//g, '_').replace(/\+/g, '-')
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || localStorage.getItem('vates-chat-token') || ''
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem('vates-chat-token')
}

/** 用博客账号登录，成功后把 token 写进与 vates-ui-v3 相同的 localStorage key */
export async function login(account, password) {
  const body = new URLSearchParams({
    account,
    password: encryptPassword(password),
    isAdmin: 'false'
  })
  const response = await fetch(`${apiBase}/user/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body
  })
  if (!response.ok) {
    throw new Error(`登录失败（HTTP ${response.status}）`)
  }
  const json = await response.json()
  if (json.code !== 200 && json.code !== 0) {
    throw new Error(json.message || '账号或密码错误')
  }
  const token = json.data?.accessToken
  if (!token) {
    throw new Error('登录响应缺少 token')
  }
  setToken(token)
  localStorage.setItem('chat-user-name', json.data.nickname || json.data.username || '')
  return json.data
}
