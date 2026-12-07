/** 读取分享链接或二维码中的32位拼单口令，不接受其他扫码内容。 */
export function invitationCodeFromText(text: string): string | null {
  let candidate = text.trim()
  const query = candidate.match(/[?&]invitationCode=([^&#]+)/)
  if (query) {
    try { candidate = decodeURIComponent(query[1]) } catch { return null }
  }
  return /^[A-Za-z0-9_-]{32}$/.test(candidate) ? candidate : null
}
