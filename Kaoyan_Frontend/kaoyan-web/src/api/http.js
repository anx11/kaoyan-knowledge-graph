import axios from 'axios'

const baseURL = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '')

const http = axios.create({
  baseURL,
  timeout: 30000
})

export const apiUrl = (path) => `${baseURL}/${String(path).replace(/^\//, '')}`

export default http
