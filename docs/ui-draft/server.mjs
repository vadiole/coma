import http from 'node:http'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const dir = path.dirname(fileURLToPath(import.meta.url))
const port = Number(process.env.PORT) || 4747
const types = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.json': 'application/json', '.css': 'text/css' }

const read = file => {
  try {
    return JSON.parse(fs.readFileSync(file, 'utf8'))
  } catch {
    return []
  }
}

const send = (res, status, body, type = 'application/json') => {
  res.writeHead(status, { 'content-type': type, 'cache-control': 'no-store' })
  res.end(body)
}

http.createServer((req, res) => {
  const url = new URL(req.url, 'http://localhost')
  if (url.pathname === '/comments') {
    const file = path.join(dir, url.searchParams.get('v') === '1' ? 'comments-v1.json' : 'comments.json')
    if (req.method === 'GET') return send(res, 200, JSON.stringify(read(file)))
    if (req.method === 'POST') {
      let body = ''
      req.on('data', chunk => (body += chunk))
      req.on('end', () => {
        try {
          const change = JSON.parse(body)
          let list = read(file)
          if (change.op === 'delete') list = list.filter(item => item.id !== change.id)
          if (change.op === 'upsert') {
            const at = list.findIndex(item => item.id === change.comment.id)
            if (at < 0) list.push(change.comment)
            else list[at] = { ...list[at], ...change.comment }
          }
          fs.writeFileSync(file, JSON.stringify(list, null, 2) + '\n')
          send(res, 200, JSON.stringify(list))
        } catch (error) {
          send(res, 400, JSON.stringify({ error: String(error) }))
        }
      })
      return
    }
    return send(res, 405, '{}')
  }
  const name = url.pathname === '/' ? 'index.html' : decodeURIComponent(url.pathname.slice(1))
  const target = path.join(dir, name)
  if (!target.startsWith(dir + path.sep)) return send(res, 403, 'Forbidden', 'text/plain')
  fs.readFile(target, (error, data) => {
    if (error) return send(res, 404, 'Not found', 'text/plain')
    send(res, 200, data, types[path.extname(target)] || 'application/octet-stream')
  })
}).listen(port, '127.0.0.1', () => console.log(`Brick UI draft: http://localhost:${port}`))
