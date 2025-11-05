const BOOKMARK_API_BASE = 'https://api.eello.site/saa/quiz'

export async function toggleBookmark(questionId, user, fetcher) {
  const email = user?.email
  const userId = user?.id

  if (!questionId || !email || !userId) {
    throw new Error('questionId, email, and user id are required to toggle bookmark')
  }

  const url = `${BOOKMARK_API_BASE}/${encodeURIComponent(questionId)}/bookmark`
  const response = await fetcher(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({ email, user_id: userId }),
  })

  if (!response.ok) {
    const errorText = await response.text().catch(() => '')
    throw new Error(
      `Failed to toggle bookmark for question ${questionId}: ${response.status}. ${errorText}`,
    )
  }

  const payload = await response.json()
  return payload
}
