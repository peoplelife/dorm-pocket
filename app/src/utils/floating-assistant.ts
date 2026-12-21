export interface Point { x: number; y: number }
export interface Bounds { left: number; right: number; top: number; bottom: number }
export interface AssistantPreference { edge: 'left' | 'right'; ratio: number }
export interface AssistantViewport {
  width: number
  height: number
  top: number
  bottom: number
  footer: number
  keyboard: number
}

export function assistantBounds(view: AssistantViewport, height: number, width = height): Bounds {
  const column = Math.min(view.width, 560)
  const left = (view.width - column) / 2 + 12
  const top = view.top + 12
  return { left, right: Math.max(left, (view.width + column) / 2 - width - 12), top,
    bottom: Math.max(top, view.height - Math.max(view.bottom, view.footer, view.keyboard) - height - 12) }
}

export function clampPoint(point: Point, bounds: Bounds): Point {
  return { x: Math.max(bounds.left, Math.min(point.x, bounds.right)),
    y: Math.max(bounds.top, Math.min(point.y, bounds.bottom)) }
}

export function dockPoint(point: Point, bounds: Bounds): Pick<AssistantPreference, 'edge' | 'ratio'> {
  const clamped = clampPoint(point, bounds)
  return { edge: clamped.x < (bounds.left + bounds.right) / 2 ? 'left' : 'right',
    ratio: bounds.bottom > bounds.top ? (clamped.y - bounds.top) / (bounds.bottom - bounds.top) : 0 }
}

export function restorePreference(value: unknown): AssistantPreference {
  const fallback: AssistantPreference = { edge: 'right', ratio: 0.85 }
  if (!value || typeof value !== 'object') return fallback
  const saved = value as Record<string, unknown>
  if (saved.version !== 1 || !['left', 'right'].includes(String(saved.edge)) ||
    typeof saved.ratio !== 'number' || !Number.isFinite(saved.ratio) || saved.ratio < 0 || saved.ratio > 1) return fallback
  return { edge: saved.edge as 'left' | 'right', ratio: saved.ratio }
}

export function updateGesture(start: Point, delta: Point, wasDragged: boolean, bounds: Bounds) {
  const dragged = wasDragged || Math.hypot(delta.x, delta.y) > 8
  return { point: dragged ? clampPoint({ x: start.x + delta.x, y: start.y + delta.y }, bounds) : start, dragged }
}
